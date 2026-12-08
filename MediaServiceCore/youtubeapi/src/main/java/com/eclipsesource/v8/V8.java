package com.eclipsesource.v8;

import com.quickjs.JSArray;
import com.quickjs.JSContext;
import com.quickjs.QuickJS;
import com.quickjs.QuickJSScriptException;

/**
 * J2V8 -> QuickJS 兼容层。
 *
 * <p>保留 j2v8 的关键 API 签名，内部全部转发到 QuickJS，让上层 7 个业务文件无需改动。
 * 只实现了本项目实际用到的能力：脚本执行、Java 回调注册、Locker、资源释放。
 * j2v8 的 32MB V8 native 库由此被约 1.2MB 的 QuickJS 替代。</p>
 */
public class V8 {
    private final QuickJS runtime;
    private final JSContext context;
    private final Locker locker = new Locker();
    private volatile boolean released = false;

    private V8(QuickJS runtime, JSContext context) {
        this.runtime = runtime;
        this.context = context;
    }

    /** 与 j2v8 V8.createV8Runtime() 对应。 */
    public static V8 createV8Runtime() {
        QuickJS runtime = QuickJS.createRuntime();
        JSContext context = runtime.createContext();
        return new V8(runtime, context);
    }

    /**
     * 执行脚本并以字符串返回。
     * j2v8 语义：结果为 undefined/非字符串时抛 V8ResultUndefined；脚本错误抛 V8ScriptExecutionException。
     */
    public String executeStringScript(String script) throws V8ScriptExecutionException {
        try {
            Object result = context.executeScript(script, null);
            if (result == null || "undefined".equals(result)) {
                throw new V8ResultUndefined();
            }
            return result instanceof String ? (String) result : String.valueOf(result);
        } catch (V8ResultUndefined e) {
            throw e;
        } catch (QuickJSScriptException e) {
            throw new V8ScriptExecutionException(e.getMessage(), e);
        } catch (Throwable e) {
            throw new V8ScriptExecutionException(e.getMessage(), e);
        }
    }

    /** 执行脚本但不取返回值。 */
    public void executeVoidScript(String script) throws V8ScriptExecutionException {
        try {
            context.executeVoidScript(script, null);
        } catch (QuickJSScriptException e) {
            throw new V8ScriptExecutionException(e.getMessage(), e);
        } catch (Throwable e) {
            throw new V8ScriptExecutionException(e.getMessage(), e);
        }
    }

    /** 调用全局 JS 函数，返回原始结果。j2v8 中此方法不抛受检异常，故用运行时异常包装。 */
    public Object executeJSFunction(String functionName, Object... args) {
        try {
            if (args == null || args.length == 0) {
                return context.executeFunction2(functionName);
            }
            return context.executeFunction2(functionName, args);
        } catch (QuickJSScriptException e) {
            throw new RuntimeException(e.getMessage(), e);
        }
    }

    /**
     * 注册 Java 回调为全局 JS 函数。
     * 把 QuickJS 的 (JSObject, JSArray) 回调签名桥接成 j2v8 的 (V8Object, V8Array)。
     */
    public void registerJavaMethod(final JavaVoidCallback callback, final String jsFunctionName) {
        context.registerJavaMethod(new com.quickjs.JavaVoidCallback() {
            @Override
            public void invoke(com.quickjs.JSObject receiver, JSArray parameters) {
                callback.invoke(new V8Object(receiver, context), new V8Array(parameters, context));
            }
        }, jsFunctionName);
    }

    /** 注册带返回值的 Java 回调。 */
    public void registerJavaMethod(final JavaCallback callback, final String jsFunctionName) {
        context.registerJavaMethod(new com.quickjs.JavaCallback() {
            @Override
            public Object invoke(com.quickjs.JSObject receiver, JSArray parameters) {
                return callback.invoke(new V8Object(receiver, context), new V8Array(parameters, context));
            }
        }, jsFunctionName);
    }

    public Locker getLocker() {
        return locker;
    }

    /** 与 j2v8 release(boolean) 对应：释放 QuickJS runtime 与 context。 */
    public void release(boolean close) {
        if (released) {
            return;
        }
        released = true;
        try {
            context.close();
        } finally {
            runtime.close();
        }
    }

    public JSContext getContext() {
        return context;
    }
}
