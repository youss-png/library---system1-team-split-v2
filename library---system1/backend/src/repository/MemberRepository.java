package repository;

import model.Member;

import java.nio.file.Path;

public class MemberRepository extends BaseRepository<Member> {
    public MemberRepository(Path file) { super(file); }

    @Override protected int idOf(Member m) { return m.getId(); }

    @Override protected String[] toRow(Member m) {
        return new String[]{String.valueOf(m.getId()), m.getName(), m.getEmail(), m.getPhone()};
    }

    @Override protected Member fromRow(String[] r) {
        return new Member(Integer.parseInt(r[0]), r[1], r[2], r[3]);
    }
}