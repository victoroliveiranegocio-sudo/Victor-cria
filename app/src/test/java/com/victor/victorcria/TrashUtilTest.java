package com.victor.victorcria;

public final class TrashUtilTest {
    public static void main(String[] args) {
        long deleted = 1766000000000L;
        check(TrashUtil.daysRemaining(deleted, deleted) == 30, "30 dias ao excluir");
        check(TrashUtil.daysRemaining(deleted, deleted + 29 * TrashUtil.DAY_MS) == 1,
                "1 dia restante");
        check(TrashUtil.daysRemaining(deleted, deleted + TrashUtil.RETENTION_MS) == 0,
                "zero ao vencer");
        check(!TrashUtil.isExpired(deleted, deleted + TrashUtil.RETENTION_MS - 1),
                "não expira antes");
        check(TrashUtil.isExpired(deleted, deleted + TrashUtil.RETENTION_MS),
                "expira em 30 dias");
        check(TrashUtil.isExpired(0, deleted), "sem data expira (não fica para sempre)");
        check(TrashUtil.isExpired(deleted + 1000, deleted), "data futura expira");
        System.out.println("TrashUtilTest: todos passaram");
    }

    private static void check(boolean cond, String nome) {
        if (!cond) throw new AssertionError("FALHOU: " + nome);
        System.out.println("ok: " + nome);
    }
}
