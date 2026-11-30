package edu.campus.recycle.ui;

import edu.campus.recycle.exception.AppException;

import javax.swing.JOptionPane;
import javax.swing.SwingWorker;
import java.awt.Component;
import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/**
 * 界面后台任务与错误提示工具（迭代三成员3新增）。
 *
 * <p>统一把耗时操作放到 {@link SwingWorker}，回到 EDT 后再更新界面；
 * 业务异常取 {@link AppException#getUserMessage()} 展示，堆栈留给日志。</p>
 */
public final class UiTasks {

    private UiTasks() {
    }

    /**
     * 在后台执行任务，成功后在 EDT 回调。
     *
     * @param parent    错误对话框的父组件，可为 {@code null}
     * @param task      后台任务
     * @param onSuccess 成功回调，运行在 EDT
     * @param onFinished 无论成功失败都执行（恢复按钮），可为 {@code null}
     * @param <T>       结果类型
     * @return 已启动的 worker，可用于取消
     */
    public static <T> SwingWorker<T, Void> run(Component parent, Callable<T> task,
                                               Consumer<T> onSuccess, Runnable onFinished) {
        return run(parent, task, onSuccess, onFinished, null);
    }

    /**
     * 在后台执行任务；失败时先交给 {@code onError}，再兜底弹窗。
     *
     * @param parent     错误对话框的父组件，可为 {@code null}
     * @param task       后台任务
     * @param onSuccess  成功回调，运行在 EDT
     * @param onFinished 无论成功失败都执行（恢复按钮），可为 {@code null}
     * @param onError    失败回调，运行在 EDT；为 {@code null} 时直接弹窗
     * @param <T>        结果类型
     * @return 已启动的 worker，可用于取消
     */
    public static <T> SwingWorker<T, Void> run(Component parent, Callable<T> task,
                                               Consumer<T> onSuccess, Runnable onFinished,
                                               Consumer<Throwable> onError) {
        SwingWorker<T, Void> worker = new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return task.call();
            }

            @Override
            protected void done() {
                if (isCancelled()) {
                    if (onFinished != null) {
                        onFinished.run();
                    }
                    return;
                }
                try {
                    T value = get();
                    if (onSuccess != null) {
                        onSuccess.accept(value);
                    }
                } catch (CancellationException ex) {
                    // 已取消的任务不展示错误，也不回写界面。
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause() == null ? ex : ex.getCause();
                    System.err.println("[ui] 后台任务失败：" + cause);
                    if (onError != null) {
                        onError.accept(cause);
                    } else {
                        showError(parent, cause);
                    }
                } finally {
                    if (onFinished != null) {
                        onFinished.run();
                    }
                }
            }
        };
        worker.execute();
        return worker;
    }

    /**
     * 弹出统一错误提示。
     *
     * @param parent 父组件，可为 {@code null}
     * @param error  异常
     */
    public static void showError(Component parent, Throwable error) {
        JOptionPane.showMessageDialog(parent, messageOf(error), "操作失败", JOptionPane.ERROR_MESSAGE);
    }

    /**
     * 提取面向用户的错误文案。
     *
     * @param error 异常，可为 {@code null}
     * @return 提示文案
     */
    public static String messageOf(Throwable error) {
        if (error == null) {
            return "未知错误";
        }
        if (error instanceof AppException) {
            return ((AppException) error).getUserMessage();
        }
        if (error instanceof IllegalStateException && error.getMessage() != null) {
            return error.getMessage();
        }
        String message = error.getMessage();
        return message == null || message.isBlank() ? error.toString() : message;
    }
}
