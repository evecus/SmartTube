package com.eclipsesource.v8;

/**
 * J2V8 兼容层：脚本返回 undefined。
 * j2v8 中 executeStringScript 遇到非字符串结果时抛出此异常。
 */
public class V8ResultUndefined extends RuntimeException {
    public V8ResultUndefined() {
        super("Result is undefined");
    }
}
