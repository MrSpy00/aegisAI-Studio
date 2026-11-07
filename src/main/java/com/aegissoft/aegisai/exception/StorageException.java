package com.aegissoft.aegisai.exception;

/**
 * Thrown when reading or writing local persistence files fails.
 */
public class StorageException extends AegisException {
    public StorageException(String message, Throwable cause) {
        super(
            "STORAGE_IO_ERR",
            message,
            "Yerel disk okuma/yazma işlemi sırasında hata oluştu. ~/.aegisai dizin izinlerini kontrol edin.",
            cause
        );
    }

    public StorageException(String message) {
        super(
            "STORAGE_VALIDATION_ERR",
            message,
            "Dosya biçimi veya boyut doğrulaması başarısız oldu."
        );
    }
}
