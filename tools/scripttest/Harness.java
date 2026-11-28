import org.json.JSONObject;
import org.mozilla.javascript.*;
import java.nio.file.*;

/** Runs convert.js exactly as the app's Engine does (Rhino, interpreted, ES6, safe objects). */
public class Harness {
    public static void main(String[] a) throws Exception {
        String src = new String(Files.readAllBytes(Paths.get(a[0])), "UTF-8");
        String input = a[1], source = a[2];
        org.mozilla.javascript.Context cx = org.mozilla.javascript.Context.enter();
        try {
            cx.setOptimizationLevel(-1);
            cx.setLanguageVersion(org.mozilla.javascript.Context.VERSION_ES6);
            ScriptableObject scope = cx.initSafeStandardObjects();
            ScriptableObject.putProperty(scope, "httpGet", new BaseFunction() {
                public Object call(org.mozilla.javascript.Context c, Scriptable s, Scriptable t, Object[] args) {
                    String url = org.mozilla.javascript.Context.toString(args[0]);
                    JSONObject h = null;
                    if (args.length > 1 && args[1] instanceof CharSequence) { try { h = new JSONObject(args[1].toString()); } catch (Exception e) {} }
                    JSONObject r = Net.get(url, h, 8000);
                    System.out.println("  GET " + r.optInt("status") + " " + url.substring(0, Math.min(110, url.length())));
                    return r.toString();
                }
            });
            ScriptableObject.putProperty(scope, "toast", new BaseFunction() {
                public Object call(org.mozilla.javascript.Context c, Scriptable s, Scriptable t, Object[] args) {
                    System.out.println("  TOAST " + org.mozilla.javascript.Context.toString(args[0])); return null;
                }
            });
            cx.evaluateString(scope, src, "convert.js", 1, null);
            Object fn = scope.get("convert", scope);
            Object res = ((Function) fn).call(cx, scope, scope, new Object[]{input, source});
            System.out.println("  RESULT " + org.mozilla.javascript.Context.toString(res));
        } catch (Throwable e) {
            System.out.println("  ENGINE ERROR (app would show 'Error: ...' and send nothing): " + e);
        } finally {
            org.mozilla.javascript.Context.exit();
        }
    }
}
