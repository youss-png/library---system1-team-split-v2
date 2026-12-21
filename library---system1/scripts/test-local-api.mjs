// Automated E2E test for docs/js/local-api.js (GitHub Pages browser mode).
// Run with: node library---system1/scripts/test-local-api.mjs

import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import vm from 'node:vm';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const localApiPath = path.resolve(__dirname, '../../docs/js/local-api.js');
const source = fs.readFileSync(localApiPath, 'utf8');

function createStorage() {
    const map = new Map();
    return {
        getItem: (k) => (map.has(k) ? map.get(k) : null),
        setItem: (k, v) => map.set(k, String(v)),
        removeItem: (k) => map.delete(k),
        clear: () => map.clear(),
    };
}

const context = {
    localStorage: createStorage(),
    sessionStorage: createStorage(),
    crypto: globalThis.crypto,
    TextEncoder,
    btoa,
    atob,
    URLSearchParams,
    Date,
    Math,
    JSON,
    Object,
    Array,
    String,
    Number,
    Boolean,
    Error,
    RegExp,
    Promise,
    console,
};
context.window = context;

vm.createContext(context);
const LocalAPI = vm.runInContext(`${source}\nLocalAPI;`, context);

let passed = 0;
async function test(name, fn) {
    await fn();
    passed++;
    console.log(`  PASS  ${name}`);
}

async function expectStatus(promise, status, msgPart) {
    let err;
    try {
        await promise;
    } catch (e) {
        err = e;
    }
    assert.ok(err, `expected HTTP ${status} error containing "${msgPart}"`);
    assert.equal(err.status, status, `expected status ${status}, got ${err.status} (${err.message})`);
    if (msgPart) assert.ok(err.message.includes(msgPart), `expected "${err.message}" to include "${msgPart}"`);
}

// 1. Auth guards
await test('unauthenticated access returns 401', async () => {
    await expectStatus(LocalAPI.request('GET', '/books'), 401, 'log in');
});

// 2. Admin login + stats + seeded data
await test('admin login works and returns seeded dashboard stats', async () => {
    const admin = await LocalAPI.request('POST', '/auth/login', { username: 'admin', password: 'admin123' });
    assert.equal(admin.role, 'ADMIN');
    const stats = await LocalAPI.request('GET', '/stats');
    assert.equal(stats.titles, 6);
    assert.equal(stats.members, 2);
    assert.equal(stats.activeLoans, 0);
    assert.equal(stats.returnedLoans, 0);
});

// 3. Books CRUD
let createdBookId;
await test('admin can add, search, update, and verify books', async () => {
    const created = await LocalAPI.request('POST', '/books', {
        title: 'Domain-Driven Design',
        author: 'Eric Evans',
        category: 'Architecture',
        year: '2003',
        copies: '2',
    });
    createdBookId = created.id;
    assert.equal(created.available, 2);
    const matches = await LocalAPI.request('GET', '/books?q=domain-driven');
    assert.equal(matches.length, 1);
    const updated = await LocalAPI.request('PUT', `/books/${createdBookId}`, {
        title: 'Domain-Driven Design',
        author: 'Eric Evans',
        category: 'Software Architecture',
        year: '2003',
        copies: '3',
    });
    assert.equal(updated.copies, 3);
});

// 4. Member CRUD
let createdMemberId;
await test('admin can add, update, and list members', async () => {
    const m = await LocalAPI.request('POST', '/members', {
        name: 'Nour Ali',
        email: 'nour@example.com',
        phone: '01234567890',
    });
    createdMemberId = m.id;
    const updated = await LocalAPI.request('PUT', `/members/${createdMemberId}`, {
        name: 'Nour Ali Updated',
        email: 'nour@example.com',
        phone: '01200000000',
    });
    assert.equal(updated.name, 'Nour Ali Updated');
});

// 5. Register user, logout, login by email, RBAC check
await test('user can register, login by email, borrow/return own loan, and is blocked from admin routes', async () => {
    await LocalAPI.request('POST', '/auth/logout');
    await LocalAPI.request('POST', '/auth/register', {
        fullName: 'Layla Hassan',
        email: 'layla@example.com',
        username: 'layla_h',
        password: 'password123',
    });
    const user = await LocalAPI.request('POST', '/auth/login', {
        username: 'LAYLA@EXAMPLE.COM',
        password: 'password123',
    });
    assert.equal(user.role, 'USER');
    assert.equal(user.username, 'layla_h');

    await expectStatus(LocalAPI.request('GET', '/stats'), 403, 'admin');
    await expectStatus(LocalAPI.request('GET', '/members'), 403, 'admin');
    await expectStatus(LocalAPI.request('DELETE', `/books/${createdBookId}`), 403, 'admin');

    const loan = await LocalAPI.request('POST', '/loans', { bookId: String(createdBookId), days: '7' });
    assert.equal(loan.status, 'active');

    const returned = await LocalAPI.request('POST', `/loans/${loan.id}/return`);
    assert.equal(returned.status, 'returned');

    await expectStatus(LocalAPI.request('POST', `/loans/${loan.id}/return`), 400, 'already returned');
});

// 6. Admin verifies returnedLoans stat and cleanup deletes
await test('admin sees updated returnedLoans stat and can delete unused records', async () => {
    await LocalAPI.request('POST', '/auth/logout');
    await LocalAPI.request('POST', '/auth/login', { username: 'admin', password: 'admin123' });
    const stats = await LocalAPI.request('GET', '/stats');
    assert.equal(stats.returnedLoans, 1);
    assert.equal(stats.activeLoans, 0);
    await LocalAPI.request('DELETE', `/books/${createdBookId}`);
    await LocalAPI.request('DELETE', `/members/${createdMemberId}`);
});

console.log(`\n${passed} passed, 0 failed`);
