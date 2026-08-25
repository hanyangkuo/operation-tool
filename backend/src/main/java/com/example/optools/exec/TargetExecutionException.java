package com.example.optools.exec;

/** 包住資料庫丟出的原始例外，訊息原樣保留，最終原封不動回給前端。 */
public class TargetExecutionException extends RuntimeException {

    public TargetExecutionException(String message, Throwable cause) {
        super(message, cause);
    }
}
