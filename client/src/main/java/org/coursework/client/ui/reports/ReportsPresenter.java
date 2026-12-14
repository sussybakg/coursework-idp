package org.coursework.client.ui.reports;

import java.nio.file.Path;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.coursework.client.document.DocumentInfo;
import org.coursework.client.report.ReportApi;
import org.coursework.client.report.ReportInfo;
import org.coursework.client.ui.async.BackgroundExecutor;
import org.coursework.client.ui.async.NetworkCall;
import org.coursework.client.ui.common.ReviewFiles;
import org.coursework.client.ui.navigation.Navigator;
import org.coursework.client.user.OperationResult;

public final class ReportsPresenter {
    private final ReportsView view;
    private final ReportApi api;
    private final NetworkCall call;
    private Runnable onCreated = () -> {};

    public ReportsPresenter(ReportsView view, ReportApi api, BackgroundExecutor executor, Navigator navigator) {
        this.view = view;
        this.api = api;
        this.call = new NetworkCall(executor, navigator, view::setBusy, view::showError);

        view.onCreate(document -> createFor(document, false));
        view.onDeliver(this::deliver);
        view.onDelete(report -> run(() -> api.deleteReport(report.id()), result -> refresh(null)));
        refresh(null);
    }

    public void onCreated(Runnable action) { onCreated = action; }

    public void createFor(DocumentInfo document, boolean ocr) {
        if (document == null) return;
        run(() -> api.createReport(document.storageKey(), ocr), result -> {
            view.clearSearch();
            onCreated.run();
            refresh(reportId(result.data()));
        });
    }

    private void refresh(Long select) {
        ReportInfo current = view.selected();
        Long key = select == null && current != null ? Long.valueOf(current.id()) : select;
        call.run(api::listReports, reports -> view.setReports(reports, key));
    }

    private void deliver(Path target) {
        ReportInfo report = view.selected();
        if (report == null) return;
        run(() -> ReviewFiles.deliver(api.exportReport(report.id()), report.filename(), target),
                result -> view.showInfo(result.message()));
    }

    private void run(Supplier<OperationResult> operation, Consumer<OperationResult> success) {
        view.clearFeedback();
        call.run(operation, result -> {
            if (result.success()) success.accept(result);
            else view.showError(result.message());
        });
    }

    private static Long reportId(String value) {
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException ignored) {
            // Older servers can return a successful response without a usable row ID.
            return null;
        }
    }
}
