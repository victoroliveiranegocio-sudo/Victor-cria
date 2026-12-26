package com.victor.victorcria;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;
/** Pool de miniaturas com prioridade: tarefa visivel recem
 *  pedida passa na frente da fila (LIFO) — rolando rapido
 *  ate o fim, a fila FIFO antiga fazia as celulas visiveis
 *  esperarem centenas de cargas obsoletas. Aquecimento e
 *  prefetch entram em baixa prioridade e nunca atrasam o
 *  que esta na tela. */
final class ThumbPool extends ThreadPoolExecutor {
    private final AtomicLong seq = new AtomicLong();
    private static final class Task implements Runnable,
            Comparable<Task> {
        final Runnable run; final long order;
        Task(Runnable r, long o) { run = r; order = o; }
        public void run() { run.run(); }
        public int compareTo(Task o) {
            return Long.compare(order, o.order);
        }
    }
    ThumbPool(int threads) {
        super(threads, threads, 0L, TimeUnit.MILLISECONDS,
                new PriorityBlockingQueue<>());
    }
    @Override public void execute(Runnable r) {
        // visivel: ordem decrescente = mais novo primeiro
        super.execute(new Task(r, -seq.incrementAndGet()));
    }
    void executeLow(Runnable r) {
        super.execute(new Task(r, 1_000_000_000L
                + seq.incrementAndGet()));
    }
}
