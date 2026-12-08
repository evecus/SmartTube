package com.eclipsesource.v8;

/**
 * J2V8 兼容层：无返回值的 Java→JS 回调。
 */
public interface JavaVoidCallback {
    void invoke(V8Object receiver, V8Array parameters);
}
