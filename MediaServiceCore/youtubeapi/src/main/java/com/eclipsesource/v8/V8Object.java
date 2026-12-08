package com.eclipsesource.v8;

import com.quickjs.JSArray;
import com.quickjs.JSContext;
import com.quickjs.JSObject;

/**
 * J2V8 兼容层：包装 QuickJS 的 JSObject，提供 j2v8 V8Object 常用 API。
 */
public class V8Object {
    protected final JSObject jsObject;
    protected final JSContext context;

    public V8Object(JSObject jsObject, JSContext context) {
        this.jsObject = jsObject;
        this.context = context;
    }

    public String getString(String key) {
        return jsObject.getString(key);
    }

    public int getInteger(String key) {
        return jsObject.getInteger(key);
    }

    public double getDouble(String key) {
        return jsObject.getDouble(key);
    }

    public boolean getBoolean(String key) {
        return jsObject.getBoolean(key);
    }

    public V8Object getObject(String key) {
        JSObject obj = jsObject.getObject(key);
        return obj == null ? null : new V8Object(obj, context);
    }

    public V8Array getArray(String key) {
        JSArray arr = jsObject.getArray(key);
        return arr == null ? null : new V8Array(arr, context);
    }

    public V8Object set(String key, String value) {
        jsObject.set(key, value);
        return this;
    }

    public V8Object set(String key, int value) {
        jsObject.set(key, value);
        return this;
    }

    public V8Object set(String key, boolean value) {
        jsObject.set(key, value);
        return this;
    }

    public JSObject getNativeObject() {
        return jsObject;
    }
}
