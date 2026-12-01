package com.example.nghenhac.data.download.resolver;
public final class ResolverException extends Exception {
    public final String code;
    public ResolverException(String code) { super(code); this.code=code; }
}
