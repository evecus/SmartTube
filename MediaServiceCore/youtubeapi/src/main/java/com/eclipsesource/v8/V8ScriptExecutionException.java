package com.eclipsesource.v8;

/**
 * J2V8 兼容层：脚本执行异常。
 * 保持与 j2v8 相同的受检异常语义，业务代码的 catch/throws 无需改动。
 */
public class V8ScriptExecutionException extends Exception {
    public V8ScriptExecutionException(String message) {
        super(message);
    }

    public V8ScriptExecutionException(String message, Throwable cause) {
        super(message, cause);
    }
}
