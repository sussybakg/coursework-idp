package org.coursework.client.ui.documents;

import org.coursework.client.document.DocumentApi;
import org.coursework.client.document.DocumentInfo;
import org.coursework.client.document.DownloadResult;
import org.coursework.client.document.TableData;
import org.coursework.client.document.TableParser;
import org.coursework.client.ui.BackgroundExecutor;
import org.coursework.client.ui.Navigator;
import org.coursework.client.ui.NetworkCall;
import org.coursework.client.user.OperationResult;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Function;

/** Логика вкладки «Документы». */
public class DocumentsPresenter {
    private final DocumentsView view;
    private final DocumentApi documentApi;
    private final NetworkCall call;

    public DocumentsPresenter(DocumentsView view, DocumentApi documentApi,
                              BackgroundExecutor executor, Navigator navigator) {
        this.view = view;
        this.documentApi = documentApi;
        this.call = new NetworkCall(executor, navigator, view::setBusy, view::showError);

        view.onUpload(this::upload);
        view.onRefresh(this::refresh);
        view.onDownload(this::download);
        view.onDelete(this::delete);
        view.onClassify(() -> analyze(documentApi::classify, "Классификация", "Тип документа"));
        view.onExtract(() -> analyze(documentApi::extractValues, "Извлечённые поля", "Значение"));
        view.onFindDuplicates(() -> analyze(documentApi::findDuplicates, "Дубликаты", "Ключ документа"));
        refresh();
    }

    private void refresh() {
        call.run(documentApi::list, (List<DocumentInfo> documents) -> {
            view.setDocuments(documents);
            view.showInfo("Документов: " + documents.size());
        });
    }

    private void upload() {
        view.chooseFileToUpload().ifPresent(file ->
                call.run(() -> documentApi.upload(file), result -> {
                    if (result.success()) {
                        view.showInfo("Документ загружен");
                        refresh();
                    } else {
                        view.showError(result.message());
                    }
                }));
    }

    private void download() {
        view.selected().ifPresentOrElse(document ->
                view.chooseSaveFile(suggestedName(document)).ifPresent(target ->
                        call.run(() -> downloadTo(document, target), result -> {
                            if (result.success()) view.showInfo("Документ сохранён: " + target);
                            else view.showError(result.message());
                        })),
                () -> view.showError("Выберите документ в списке"));
    }

    /** Выполняется в фоновом потоке: запрос к серверу и запись файла. */
    private DownloadResult downloadTo(DocumentInfo document, Path target) {
        DownloadResult result = documentApi.download(document.storageKey());
        if (!result.success()) return result;
        try {
            Files.write(target, result.content());
            return result;
        } catch (IOException e) {
            return new DownloadResult(false, "Не удалось сохранить файл: " + e.getMessage(), null, null);
        }
    }

    private void delete() {
        view.selected().ifPresentOrElse(document -> {
            if (!view.confirmDelete(document)) return;
            call.run(() -> documentApi.delete(document.storageKey()), result -> {
                if (result.success()) {
                    view.showInfo(result.message());
                    view.clearResult();
                    refresh();
                } else {
                    view.showError(result.message());
                }
            });
        }, () -> view.showError("Выберите документ в списке"));
    }

    /** Классификация, извлечение полей и поиск дубликатов отличаются только вызовом API и заголовками таблицы. */
    private void analyze(Function<String, OperationResult> operation, String title, String valueColumn) {
        view.selected().ifPresentOrElse(document ->
                call.run(() -> operation.apply(document.storageKey()), result -> {
                    if (!result.success()) {
                        view.showError(result.message());
                        return;
                    }
                    TableData table = TableParser.parse(result.data(), valueColumn);
                    view.showTable(title + ": " + document, table);
                    if (table.isEmpty()) view.showInfo(title + ": ничего не найдено");
                    else view.showInfo(result.message());
                }),
                () -> view.showError("Выберите документ в списке"));
    }

    /** Имя файла из списка не считается путём: берём только последнюю часть. */
    private static String suggestedName(DocumentInfo document) {
        String name = document.filename().isEmpty() ? "document" : document.filename();
        return Path.of(name).getFileName().toString();
    }
}
