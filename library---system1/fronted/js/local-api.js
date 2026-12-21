/* Browser-side backend for static hosts (such as GitHub Pages) when no live Java API URL is configured.
 * Mirrors the exact REST API contract, validation rules, roles, and sample data of the Java server.
 * Data is persisted per browser in localStorage, and sessions live in sessionStorage.
 */
const LocalAPI = (() => {
    const DB_KEY = 'libraryLocalDb_v1';
    const SESSIONS_KEY = 'libraryLocalSessions_v1';
    const TOKEN_KEY = 'libraryLocalToken_v1';
    const MAX_ACTIVE_LOANS_PER_MEMBER = 5;
    const PBKDF2_ITERATIONS = 100000;

    function apiError(status, message) {
        const err = new Error(message);
        err.status = status;
        return err;
    }

    function clean(v) { return v == null ? '' : String(v).trim(); }

    function todayIso() {
        const d = new Date();
        const y = d.getFullYear();
        const m = String(d.getMonth() + 1).padStart(2, '0');
        const day = String(d.getDate()).padStart(2, '0');
        return `${y}-${m}-${day}`;
    }

    function addDaysIso(days) {
        const d = new Date();
        d.setDate(d.getDate() + days);
        const y = d.getFullYear();
        const m = String(d.getMonth() + 1).padStart(2, '0');
        const day = String(d.getDate()).padStart(2, '0');
        return `${y}-${m}-${day}`;
    }

    function parseIntField(raw, label, fallback) {
        const s = clean(raw);
        if (!s) return fallback;
        if (!/^-?\d+$/.test(s)) throw apiError(400, label + ' must be a number');
        return parseInt(s, 10);
    }

    function parseId(seg) {
        if (!/^\d+$/.test(seg)) throw apiError(400, 'Invalid id');
        return parseInt(seg, 10);
    }

    function nextId(list) {
        return list.reduce((max, item) => Math.max(max, item.id || 0), 0) + 1;
    }

    function bytesToBase64(bytes) {
        let bin = '';
        for (let i = 0; i < bytes.length; i++) bin += String.fromCharCode(bytes[i]);
        return btoa(bin);
    }

    function base64ToBytes(b64) {
        const bin = atob(b64);
        const out = new Uint8Array(bin.length);
        for (let i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
        return out;
    }

    function randomBytes(len) {
        const arr = new Uint8Array(len);
        if (window.crypto && window.crypto.getRandomValues) {
            window.crypto.getRandomValues(arr);
        } else {
            for (let i = 0; i < len; i++) arr[i] = Math.floor(Math.random() * 256);
        }
        return arr;
    }

    async function pbkdf2Hash(password, saltBytes) {
        if (window.crypto && window.crypto.subtle) {
            const enc = new TextEncoder();
            const key = await window.crypto.subtle.importKey(
                'raw', enc.encode(password), 'PBKDF2', false, ['deriveBits']
            );
            const bits = await window.crypto.subtle.deriveBits(
                { name: 'PBKDF2', salt: saltBytes, iterations: PBKDF2_ITERATIONS, hash: 'SHA-256' },
                key, 256
            );
            return 'p:' + bytesToBase64(new Uint8Array(bits));
        }
        // Fallback only for insecure non-localhost origins where Web Crypto subtle is unavailable.
        const saltHex = bytesToBase64(saltBytes);
        let h = 2166136261;
        const input = saltHex + ':' + password;
        for (let i = 0; i < input.length; i++) {
            h ^= input.charCodeAt(i);
            h = Math.imul(h, 16777619);
        }
        return 'f:' + (h >>> 0).toString(16);
    }

    async function hashPassword(password) {
        const salt = randomBytes(16);
        const derived = await pbkdf2Hash(password, salt);
        return bytesToBase64(salt) + ':' + derived;
    }

    async function verifyPassword(password, stored) {
        if (!stored || typeof stored !== 'string') return false;
        const idx = stored.indexOf(':');
        if (idx < 0) return false;
        const saltB64 = stored.slice(0, idx);
        const expected = stored.slice(idx + 1);
        const actual = await pbkdf2Hash(password == null ? '' : String(password), base64ToBytes(saltB64));
        if (actual.length !== expected.length) return false;
        let diff = 0;
        for (let i = 0; i < actual.length; i++) diff |= actual.charCodeAt(i) ^ expected.charCodeAt(i);
        return diff === 0;
    }

    function readJson(storage, key, fallback) {
        try {
            const raw = storage.getItem(key);
            return raw ? JSON.parse(raw) : fallback;
        } catch (e) {
            return fallback;
        }
    }

    function writeJson(storage, key, value) {
        storage.setItem(key, JSON.stringify(value));
    }

    let dbInitPromise = null;

    async function loadDb() {
        const existing = readJson(localStorage, DB_KEY, null);
        if (existing && Array.isArray(existing.books) && Array.isArray(existing.members)
            && Array.isArray(existing.loans) && Array.isArray(existing.users)) {
            return existing;
        }
        if (!dbInitPromise) {
            dbInitPromise = (async () => {
                const adminHash = await hashPassword('admin123');
                const fresh = {
                    books: [
                        { id: 1, title: 'The Pragmatic Programmer', author: 'Andrew Hunt, David Thomas', category: 'Programming', year: 1999, copies: 3 },
                        { id: 2, title: 'Clean Code', author: 'Robert C. Martin', category: 'Programming', year: 2008, copies: 2 },
                        { id: 3, title: 'Introduction to Algorithms', author: 'Thomas H. Cormen', category: 'Computer Science', year: 1990, copies: 2 },
                        { id: 4, title: 'Digital Design', author: 'M. Morris Mano', category: 'Engineering', year: 1984, copies: 4 },
                        { id: 5, title: 'Calculus: Early Transcendentals', author: 'James Stewart', category: 'Mathematics', year: 1987, copies: 3 },
                        { id: 6, title: 'The Hobbit', author: 'J.R.R. Tolkien', category: 'Fiction', year: 1937, copies: 2 },
                    ],
                    members: [
                        { id: 1, name: 'Sara Ahmed', email: 'sara.ahmed@example.com', phone: '01012345678' },
                        { id: 2, name: 'Omar Hassan', email: 'omar.hassan@example.com', phone: '01198765432' },
                    ],
                    loans: [],
                    users: [
                        { id: 1, username: 'admin', passwordHash: adminHash, role: 'ADMIN', memberId: 0 },
                    ],
                };
                writeJson(localStorage, DB_KEY, fresh);
                dbInitPromise = null;
                return fresh;
            })();
        }
        return dbInitPromise;
    }

    function saveDb(db) {
        writeJson(localStorage, DB_KEY, db);
    }

    function getSessions() {
        return readJson(localStorage, SESSIONS_KEY, {});
    }

    function saveSessions(sessions) {
        writeJson(localStorage, SESSIONS_KEY, sessions);
    }

    function getCurrentToken() {
        try { return sessionStorage.getItem(TOKEN_KEY) || ''; } catch (e) { return ''; }
    }

    function setCurrentToken(token) {
        try {
            if (token) sessionStorage.setItem(TOKEN_KEY, token);
            else sessionStorage.removeItem(TOKEN_KEY);
        } catch (e) {}
    }

    function getCurrentUser(db) {
        const token = getCurrentToken();
        if (!token) return null;
        const sessions = getSessions();
        const userId = sessions[token];
        if (!userId) return null;
        return db.users.find((u) => u.id === userId) || null;
    }

    function requireAdmin(user) {
        if (!user || user.role !== 'ADMIN') throw apiError(403, 'Only the admin can do this');
    }

    function activeLoansForBook(db, bookId) {
        return db.loans.filter((l) => l.bookId === bookId && !l.returnDate).length;
    }

    function activeLoansForMember(db, memberId) {
        return db.loans.filter((l) => l.memberId === memberId && !l.returnDate).length;
    }

    function isOverdue(loan) {
        return !loan.returnDate && loan.dueDate < todayIso();
    }

    function loanStatus(loan) {
        if (loan.returnDate) return 'returned';
        return isOverdue(loan) ? 'overdue' : 'active';
    }

    function bookView(db, b) {
        return {
            id: b.id,
            title: b.title,
            author: b.author,
            category: b.category,
            year: b.year,
            copies: b.copies,
            available: b.copies - activeLoansForBook(db, b.id),
        };
    }

    function memberView(db, m) {
        return {
            id: m.id,
            name: m.name,
            email: m.email,
            phone: m.phone,
            activeLoans: activeLoansForMember(db, m.id),
        };
    }

    function loanView(db, l) {
        const book = db.books.find((b) => b.id === l.bookId);
        const member = db.members.find((m) => m.id === l.memberId);
        return {
            id: l.id,
            bookId: l.bookId,
            bookTitle: book ? book.title : '(deleted book)',
            memberId: l.memberId,
            memberName: member ? member.name : '(deleted member)',
            loanDate: l.loanDate,
            dueDate: l.dueDate,
            returnDate: l.returnDate || null,
            status: loanStatus(l),
        };
    }

    function userView(db, u) {
        const member = u.memberId > 0 ? db.members.find((m) => m.id === u.memberId) : null;
        return {
            id: u.id,
            username: u.username,
            name: u.role === 'ADMIN' ? 'Administrator' : (member ? member.name : u.username),
            role: u.role,
            memberId: u.memberId,
        };
    }

    function validateBook(title, author, year, copies) {
        if (!clean(title)) throw apiError(400, 'Title is required');
        if (!clean(author)) throw apiError(400, 'Author is required');
        const maxYear = new Date().getFullYear() + 1;
        if (year !== 0 && (year < 1000 || year > maxYear)) {
            throw apiError(400, 'Enter a valid publication year');
        }
        if (copies < 1 || copies > 999) throw apiError(400, 'Copies must be between 1 and 999');
    }

    function validateMember(name, email) {
        if (!clean(name)) throw apiError(400, 'Name is required');
        const e = clean(email);
        if (e && !/^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(e)) {
            throw apiError(400, 'Enter a valid email address');
        }
    }

    function checkPassword(password) {
        if (!password || String(password).length < 6) {
            throw apiError(400, 'Password must be at least 6 characters');
        }
    }

    function findUniqueUserByEmail(db, email) {
        const target = email.toLowerCase();
        let match = null;
        for (const u of db.users) {
            if (u.role === 'ADMIN' || u.memberId <= 0) continue;
            const m = db.members.find((mem) => mem.id === u.memberId);
            if (m && m.email && m.email.toLowerCase() === target) {
                if (match) return null;
                match = u;
            }
        }
        return match;
    }

    function parseUrl(url) {
        const [pathPart, queryPart = ''] = String(url).split('?', 2);
        const seg = pathPart.split('/').filter(Boolean);
        const query = Object.fromEntries(new URLSearchParams(queryPart).entries());
        return { seg, query };
    }

    async function request(method, url, data = {}) {
        const db = await loadDb();
        const { seg, query } = parseUrl(url);
        const p = { ...query, ...(data || {}) };
        const user = getCurrentUser(db);

        // Auth routes
        if (seg[0] === 'auth') {
            const action = seg.length === 2 ? seg[1] : '';
            if (action === 'login' && method === 'POST') {
                const input = clean(p.username);
                let found = db.users.find((u) => u.username.toLowerCase() === input.toLowerCase()) || null;
                if (!found && input.includes('@')) found = findUniqueUserByEmail(db, input);
                if (!found || !(await verifyPassword(p.password, found.passwordHash))) {
                    throw apiError(401, 'Wrong username or password');
                }
                const token = bytesToBase64(randomBytes(24)).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
                const sessions = getSessions();
                sessions[token] = found.id;
                saveSessions(sessions);
                setCurrentToken(token);
                return { ...userView(db, found), token };
            }
            if (action === 'register' && method === 'POST') {
                const username = clean(p.username);
                if (!/^[A-Za-z0-9_]{3,20}$/.test(username)) {
                    throw apiError(400, 'Username must be 3-20 characters: letters, numbers or _');
                }
                if (db.users.some((u) => u.username.toLowerCase() === username.toLowerCase())) {
                    throw apiError(400, 'This username is already taken');
                }
                checkPassword(p.password);
                const fullName = clean(p.fullName);
                if (!fullName) throw apiError(400, 'Full name is required');
                validateMember(fullName, p.email);

                const member = { id: nextId(db.members), name: fullName, email: clean(p.email), phone: '' };
                db.members.push(member);
                const passwordHash = await hashPassword(p.password);
                db.users.push({ id: nextId(db.users), username, passwordHash, role: 'USER', memberId: member.id });
                saveDb(db);
                return { ok: true };
            }
            if (action === 'logout' && method === 'POST') {
                const token = getCurrentToken();
                if (token) {
                    const sessions = getSessions();
                    delete sessions[token];
                    saveSessions(sessions);
                }
                setCurrentToken('');
                return { ok: true };
            }
            if (action === 'me' && method === 'GET') {
                if (!user) throw apiError(401, 'Not logged in');
                return userView(db, user);
            }
            if (action === 'password' && method === 'POST') {
                if (!user) throw apiError(401, 'Please log in first');
                if (!(await verifyPassword(p.currentPassword, user.passwordHash))) {
                    throw apiError(400, 'Your current password is wrong');
                }
                checkPassword(p.newPassword);
                user.passwordHash = await hashPassword(p.newPassword);
                saveDb(db);
                return { ok: true };
            }
            throw apiError(404, 'Unknown endpoint');
        }

        // Protected routes
        if (!user) throw apiError(401, 'Please log in first');

        if (seg[0] === 'stats' && method === 'GET' && seg.length === 1) {
            requireAdmin(user);
            const copies = db.books.reduce((sum, b) => sum + b.copies, 0);
            const active = db.loans.filter((l) => !l.returnDate).length;
            return {
                titles: db.books.length,
                copies,
                available: copies - active,
                members: db.members.length,
                activeLoans: active,
                returnedLoans: db.loans.filter((l) => !!l.returnDate).length,
                overdue: db.loans.filter(isOverdue).length,
            };
        }

        if (seg[0] === 'books') {
            if (method !== 'GET') requireAdmin(user);
            if (seg.length === 1 && method === 'GET') {
                const q = clean(p.q).toLowerCase();
                return db.books
                    .filter((b) => !q
                        || b.title.toLowerCase().includes(q)
                        || b.author.toLowerCase().includes(q)
                        || b.category.toLowerCase().includes(q))
                    .sort((a, b) => a.title.toLowerCase().localeCompare(b.title.toLowerCase()))
                    .map((b) => bookView(db, b));
            }
            if (seg.length === 1 && method === 'POST') {
                const year = parseIntField(p.year, 'Year', 0);
                const copies = parseIntField(p.copies, 'Copies', 1);
                validateBook(p.title, p.author, year, copies);
                const book = {
                    id: nextId(db.books),
                    title: clean(p.title),
                    author: clean(p.author),
                    category: clean(p.category),
                    year,
                    copies,
                };
                db.books.push(book);
                saveDb(db);
                return bookView(db, book);
            }
            if (seg.length === 2 && method === 'PUT') {
                const id = parseId(seg[1]);
                const book = db.books.find((b) => b.id === id);
                if (!book) throw apiError(404, 'Book not found');
                const year = parseIntField(p.year, 'Year', 0);
                const copies = parseIntField(p.copies, 'Copies', 1);
                validateBook(p.title, p.author, year, copies);
                const borrowed = activeLoansForBook(db, id);
                if (copies < borrowed) {
                    throw apiError(400, "Copies can't be lower than the " + borrowed + ' currently borrowed');
                }
                book.title = clean(p.title);
                book.author = clean(p.author);
                book.category = clean(p.category);
                book.year = year;
                book.copies = copies;
                saveDb(db);
                return bookView(db, book);
            }
            if (seg.length === 2 && method === 'DELETE') {
                const id = parseId(seg[1]);
                const idx = db.books.findIndex((b) => b.id === id);
                if (idx < 0) throw apiError(404, 'Book not found');
                if (activeLoansForBook(db, id) > 0) {
                    throw apiError(400, 'This book is currently borrowed. Return it before deleting.');
                }
                db.books.splice(idx, 1);
                saveDb(db);
                return { ok: true };
            }
        }

        if (seg[0] === 'members') {
            requireAdmin(user);
            if (seg.length === 1 && method === 'GET') {
                return [...db.members]
                    .sort((a, b) => a.name.toLowerCase().localeCompare(b.name.toLowerCase()))
                    .map((m) => memberView(db, m));
            }
            if (seg.length === 1 && method === 'POST') {
                validateMember(p.name, p.email);
                const member = {
                    id: nextId(db.members),
                    name: clean(p.name),
                    email: clean(p.email),
                    phone: clean(p.phone),
                };
                db.members.push(member);
                saveDb(db);
                return memberView(db, member);
            }
            if (seg.length === 2 && method === 'PUT') {
                const id = parseId(seg[1]);
                const member = db.members.find((m) => m.id === id);
                if (!member) throw apiError(404, 'Member not found');
                validateMember(p.name, p.email);
                member.name = clean(p.name);
                member.email = clean(p.email);
                member.phone = clean(p.phone);
                saveDb(db);
                return memberView(db, member);
            }
            if (seg.length === 2 && method === 'DELETE') {
                const id = parseId(seg[1]);
                const idx = db.members.findIndex((m) => m.id === id);
                if (idx < 0) throw apiError(404, 'Member not found');
                if (activeLoansForMember(db, id) > 0) {
                    throw apiError(400, 'This member still has borrowed books. Return them first.');
                }
                db.members.splice(idx, 1);
                const removedUserIds = db.users
                    .filter((u) => u.role !== 'ADMIN' && u.memberId === id)
                    .map((u) => u.id);
                db.users = db.users.filter((u) => !removedUserIds.includes(u.id));
                const sessions = getSessions();
                Object.keys(sessions).forEach((t) => {
                    if (removedUserIds.includes(sessions[t])) delete sessions[t];
                });
                saveSessions(sessions);
                saveDb(db);
                return { ok: true };
            }
        }

        if (seg[0] === 'loans') {
            if (seg.length === 1 && method === 'GET') {
                const list = [...db.loans].sort((a, b) => b.id - a.id);
                const visible = user.role === 'ADMIN' ? list : list.filter((l) => l.memberId === user.memberId);
                return visible.map((l) => loanView(db, l));
            }
            if (seg.length === 1 && method === 'POST') {
                const bookId = parseIntField(p.bookId, 'Book', -1);
                const memberId = user.role === 'ADMIN' ? parseIntField(p.memberId, 'Member', -1) : user.memberId;
                const days = parseIntField(p.days, 'Loan period', 14);
                const book = db.books.find((b) => b.id === bookId);
                if (!book) throw apiError(404, 'Book not found');
                const member = db.members.find((m) => m.id === memberId);
                if (!member) throw apiError(404, 'Member not found');
                if (days < 1 || days > 60) throw apiError(400, 'Loan period must be between 1 and 60 days');
                if (book.copies - activeLoansForBook(db, bookId) <= 0) {
                    throw apiError(400, 'No copies of this book are available');
                }
                if (activeLoansForMember(db, memberId) >= MAX_ACTIVE_LOANS_PER_MEMBER) {
                    throw apiError(400, 'This member already has ' + MAX_ACTIVE_LOANS_PER_MEMBER + ' books borrowed');
                }
                const loan = {
                    id: nextId(db.loans),
                    bookId,
                    memberId,
                    loanDate: todayIso(),
                    dueDate: addDaysIso(days),
                    returnDate: null,
                };
                db.loans.push(loan);
                saveDb(db);
                return loanView(db, loan);
            }
            if (seg.length === 3 && seg[2] === 'return' && method === 'POST') {
                const loanId = parseId(seg[1]);
                const loan = db.loans.find((l) => l.id === loanId);
                if (!loan) throw apiError(404, 'Loan not found');
                if (user.role !== 'ADMIN' && loan.memberId !== user.memberId) {
                    throw apiError(403, "This isn't your loan");
                }
                if (loan.returnDate) throw apiError(400, 'This book was already returned');
                loan.returnDate = todayIso();
                saveDb(db);
                return loanView(db, loan);
            }
        }

        throw apiError(404, 'Unknown endpoint');
    }

    return {
        request,
        clearToken: () => setCurrentToken(''),
    };
})();
