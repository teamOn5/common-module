package com.msa.common.core.error;

public record ServerErrorEvent(String code, String method, String path, String exceptionName, String detail) {
}
