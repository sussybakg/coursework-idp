package org.coursework.client.ui.settings;

import java.util.List;

final class EnvReference {
    record Variable(String name, String defaultValue, String description) {}

    static final List<Variable> VARIABLES = List.of(
            new Variable("SERVER_ADDRESS", "localhost", "Клиент: адрес сервера"),
            new Variable("SERVER_PORT", "6666", "Клиент и сервер: порт подключения"),
            new Variable("CONNECT_TIMEOUT", "3000", "Клиент: ожидание подключения, мс"),
            new Variable("READ_TIMEOUT", "300000", "Клиент: ожидание ответа, мс"),
            new Variable("DB_URL", "Локальный PostgreSQL", "Сервер: явный JDBC-адрес PostgreSQL"),
            new Variable("DB_NAME", "coursework_idp", "Имя базы PostgreSQL"),
            new Variable("DB_PORT", "5432", "Порт PostgreSQL для запуска сервера вне Docker"),
            new Variable("DB_PUBLISH_PORT", "15432", "Порт PostgreSQL, публикуемый Docker Compose"),
            new Variable("DB_USERNAME", "idp_server в Compose", "Сервер: логин PostgreSQL, обязателен вне Compose"),
            new Variable("DB_PASSWORD", "Обязательно", "Сервер: пароль PostgreSQL"),
            new Variable("DEFAULT_USERNAME", "admin в Compose", "Логин первого администратора, обязателен вне Compose"),
            new Variable("DEFAULT_PASSWORD", "Обязательно", "Пароль первого администратора"),
            new Variable("MAX_USERS", "5", "Сервер: лимит одновременных соединений"),
            new Variable("SO_TIMEOUT", "300000", "Сервер: таймаут чтения из сокета, мс"),
            new Variable("HIBERNATE_SHOW_SQL", "false", "Сервер: вывод SQL в лог"),
            new Variable("STORAGE_DIR", "uploads", "Каталог документов, /data/uploads в Docker"),
            new Variable("REPORTS_DIR", "reports", "Каталог отчётов, /data/reports в Docker"),
            new Variable("LOG_DIR", "logs", "Каталог логов, /data/logs в Docker"),
            new Variable("DOCUMENT_CHARSET", "UTF-8", "Кодировка текстовых документов"),
            new Variable("STORAGE_GC_GRACE_PERIOD_MINUTES", "1440", "Минимальный возраст файла для очистки, мин"),
            new Variable("STORAGE_GC_FREQUENCY_MINUTES", "1440", "Интервал очистки, мин"),
            new Variable("STORAGE_GC_BATCH_LIMIT", "10000", "Лимит файлов за один запуск очистки"),
            new Variable("DROP_SCORE", "0.5", "OCR: минимальная уверенность распознавания"),
            new Variable("REC_H", "48", "OCR: высота входного изображения распознавания"),
            new Variable("REC_MIN_W", "320", "OCR: минимальная ширина для распознавания"),
            new Variable("REC_MEAN", "0.5,0.5,0.5", "OCR: средние каналов для распознавания"),
            new Variable("REC_STD", "0.5,0.5,0.5", "OCR: отклонения каналов для распознавания"),
            new Variable("DET_MAX_SIDE", "3200", "OCR: максимальная сторона изображения для поиска текста"),
            new Variable("DET_THRESH", "0.3", "OCR: порог карты вероятностей текста"),
            new Variable("BOX_THRESH", "0.6", "OCR: порог уверенности текстовой области"),
            new Variable("UNCLIP_RATIO", "1.5", "OCR: коэффициент расширения текстовой области"),
            new Variable("MIN_SIZE", "3", "OCR: минимальный размер текстовой области"),
            new Variable("MAX_CANDIDATES", "1000", "OCR: предел числа кандидатов в текстовые области"),
            new Variable("DET_MEAN", "0.485,0.456,0.406", "OCR: средние каналов для поиска текста"),
            new Variable("DET_STD", "0.229,0.224,0.225", "OCR: отклонения каналов для поиска текста"),
            new Variable("DET_PATH", "backend/ocr_models/det.onnx", "OCR: путь к модели поиска текста"),
            new Variable("REC_PATH", "backend/ocr_models/rec.onnx", "OCR: путь к модели распознавания"),
            new Variable("DICT_PATH", "backend/ocr_models/dict.txt", "OCR: путь к словарю символов"));

    private EnvReference() {}
}
