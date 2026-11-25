package org.coursework.network.protocol;

public enum Operation {
    // document oriented operations
    UPLOAD_DOCUMENT,
    GET_DOCUMENT_LIST,
    DOWNLOAD_DOCUMENT,
    DELETE_DOCUMENT,
    FIND_DUPLICATES,

    // user oriented operations
    LOGIN,
    REGISTER,
    DISCONNECT,
    LOGOUT,
    DELETE_USER,

    // analysis
    CLASSIFY,
    EXTRACT_TEXT,
    SUMMARIZE,
    VALIDATE,
    EXTRACT_VALUES,
    CREATE_REPORT,
    EXPORT,
    START_OCR,
    GET_DOCUMENT_STATUS,

    // reports
    GET_REPORT_LIST,
    DELETE_REPORT
}
