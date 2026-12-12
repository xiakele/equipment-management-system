package equipmentdesk.ui;

import javax.swing.SwingWorker;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Supplier;

final class SwingTask {
    private SwingTask() {
    }

    static <T> void start(Supplier<T> work, Consumer<T> onSuccess, Runnable onFailure) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() {
                return work.get();
            }

            @Override
            protected void done() {
                // Deliver results and restore the busy UI on Swing's event thread.
                T result;
                try {
                    result = get();
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    onFailure.run();
                    return;
                } catch (ExecutionException exception) {
                    System.getLogger(SwingTask.class.getName()).log(System.Logger.Level.ERROR,
                            "Background operation failed", exception.getCause());
                    onFailure.run();
                    return;
                }
                onSuccess.accept(result);
            }
        }.execute();
    }
}
