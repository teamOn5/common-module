package com.msa.common.core.error;

@FunctionalInterface
public interface ServerErrorNotifier {

    ServerErrorNotifier NONE = event -> {
    };

    void onServerError(ServerErrorEvent event);
}
