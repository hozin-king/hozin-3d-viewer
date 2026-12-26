package id.hozinking.viewer3d;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.List;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/** Hozin 3D Viewer: penampil mesh OBJ aset FF22LAN/BUSSID, kode sendiri. */
public class MainActivity extends Activity {
    private static final int REQ_OPEN = 7;
    private ViewerView viewer;
    private TextView info;
    private LinearLayout recentBox;
    private SQLiteDatabase db;

    private static final String[][] SAMPLES = {
        {"AK-47", "1P_PW_AK47", "models/ak47__b8b5eb458e2f2e240adb05576259e4d4.obj"},
        {"Roadster", "Vehicle_Roadster_Default_LOD0", "models/roadster__ef05c60c0311d7e43aac3a0e5a69a0a4.obj"},
        {"Motor", "MOTO_Body_LOD0", "models/motor__dfd505783b7cea345a96910e8b443136.obj"},
        {"Rumah Kota", "Town_House009_LOD0", "models/rumah__c2dcec6d388ebb243b5725bd9ff16cfa.obj"},
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        db = openOrCreateDatabase("viewer3d.db", MODE_PRIVATE, null);
        db.execSQL("CREATE TABLE IF NOT EXISTS recent(name TEXT PRIMARY KEY, uri TEXT, ts INTEGER)");

        FrameLayout root = new FrameLayout(this);
        viewer = new ViewerView(this);
        root.addView(viewer, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.VERTICAL);
        top.setPadding(dp(14), dp(12), dp(14), dp(10));
        top.setBackground(glass(0xCC0B2B33, 18));
        TextView title = new TextView(this);
        title.setText("Hozin 3D Viewer");
        title.setTextColor(Color.WHITE);
        title.setTextSize(20);
        top.addView(title);
        info = new TextView(this);
        info.setTextColor(0xFFBFE3EA);
        info.setTextSize(12);
        top.addView(info);

        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        for (String[] s : SAMPLES) {
            Button btn = chip(s[0]);
            btn.setOnClickListener(v -> loadAsset(s));
            chips.addView(btn);
        }
        Button open = chip("Buka OBJ…");
        open.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.setType("*/*");
            i.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(i, REQ_OPEN);
        });
        chips.addView(open);
        Button spin = chip("Putar otomatis");
        spin.setOnClickListener(v -> viewer.autoRotate = !viewer.autoRotate);
        chips.addView(spin);
        Button wire = chip("Wireframe");
        wire.setOnClickListener(v -> viewer.wireframe = !viewer.wireframe);
        chips.addView(wire);
        scroll.addView(chips);
        top.addView(scroll);

        recentBox = new LinearLayout(this);
        recentBox.setOrientation(LinearLayout.VERTICAL);
        top.addView(recentBox);
        refreshRecent();

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-1, -2);
        lp.gravity = Gravity.TOP;
        lp.setMargins(dp(10), dp(10), dp(10), 0);
        root.addView(top, lp);

        TextView hint = new TextView(this);
        hint.setText("Geser: putar  •  Cubit: zoom  •  Dua jari geser: geser posisi");
        hint.setTextColor(0xFFDFF6FA);
        hint.setTextSize(12);
        hint.setPadding(dp(14), dp(8), dp(14), dp(8));
        hint.setBackground(glass(0x990B2B33, 14));
        FrameLayout.LayoutParams hp = new FrameLayout.LayoutParams(-2, -2);
        hp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        hp.setMargins(dp(10), 0, dp(10), dp(12));
        root.addView(hint, hp);

        setContentView(root);
        loadAsset(SAMPLES[0]);
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    private GradientDrawable glass(int color, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radius));
        g.setStroke(dp(1), 0x55FFFFFF);
        return g;
    }

    private Button chip(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(Color.WHITE);
        b.setTextSize(13);
        b.setAllCaps(false);
        b.setBackground(glass(0x663EC6D8, 20));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, dp(40));
        lp.setMargins(0, dp(8), dp(8), dp(2));
        b.setLayoutParams(lp);
        b.setPadding(dp(14), 0, dp(14), 0);
        return b;
    }

    private void loadAsset(String[] s) {
        new Thread(() -> {
            try (InputStream in = getAssets().open(s[2])) {
                Mesh m = ObjParser.parse(in);
                runOnUiThread(() -> show(m, s[0] + " — " + s[1]));
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this, "Gagal memuat: " + e.getMessage(), Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    private void show(Mesh m, String label) {
        viewer.setMesh(m);
        info.setText(label + "\n" + m.vertexCount + " titik • " + m.triangleCount + " segitiga");
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != REQ_OPEN || res != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        try {
            getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (Exception ignored) { }
        String name = uri.getLastPathSegment();
        if (name == null) name = "OBJ";
        final String label = name;
        new Thread(() -> {
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                Mesh m = ObjParser.parse(in);
                db.execSQL("INSERT OR REPLACE INTO recent(name,uri,ts) VALUES(?,?,?)",
                        new Object[]{label, uri.toString(), System.currentTimeMillis()});
                runOnUiThread(() -> { show(m, label); refreshRecent(); });
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this, "Gagal membuka OBJ: " + e.getMessage(), Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    private void refreshRecent() {
        recentBox.removeAllViews();
        try (Cursor c = db.rawQuery("SELECT name,uri FROM recent ORDER BY ts DESC LIMIT 5", null)) {
            while (c.moveToNext()) {
                String name = c.getString(0), uri = c.getString(1);
                TextView t = new TextView(this);
                t.setText("Terakhir: " + name);
                t.setTextColor(0xFF9ADBE8);
                t.setTextSize(12);
                t.setPadding(0, dp(4), 0, 0);
                t.setOnClickListener(v -> {
                    Intent i = new Intent();
                    i.setData(Uri.parse(uri));
                    onActivityResult(REQ_OPEN, RESULT_OK, i);
                });
                recentBox.addView(t);
            }
        } catch (Exception ignored) { }
    }

    @Override protected void onPause() { super.onPause(); viewer.onPause(); }
    @Override protected void onResume() { super.onResume(); viewer.onResume(); }

    // ---------- Mesh + parser OBJ ----------
    static class Mesh {
        FloatBuffer positions, normals;
        int vertexCount, triangleCount;
        float radius = 1f;
    }

    static class ObjParser {
        static Mesh parse(InputStream in) throws Exception {
            List<float[]> v = new ArrayList<>(), vn = new ArrayList<>();
            List<float[]> outP = new ArrayList<>(), outN = new ArrayList<>();
            BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            String line;
            float maxR = 0.0001f;
            while ((line = r.readLine()) != null) {
                if (line.startsWith("v ")) {
                    String[] p = line.trim().split("\\s+");
                    float[] a = {f(p[1]), f(p[2]), f(p[3])};
                    v.add(a);
                    maxR = Math.max(maxR, (float) Math.sqrt(a[0]*a[0] + a[1]*a[1] + a[2]*a[2]));
                } else if (line.startsWith("vn ")) {
                    String[] p = line.trim().split("\\s+");
                    vn.add(new float[]{f(p[1]), f(p[2]), f(p[3])});
                } else if (line.startsWith("f ")) {
                    String[] p = line.trim().split("\\s+");
                    // triangulasi kipas untuk poligon >3 titik
                    for (int i = 2; i + 1 < p.length; i++) {
                        addVert(p[1], v, vn, outP, outN);
                        addVert(p[i], v, vn, outP, outN);
                        addVert(p[i + 1], v, vn, outP, outN);
                    }
                }
            }
            if (outP.isEmpty()) throw new Exception("tidak ada muka (f) di OBJ");
            // pusatkan model di titik asal
            float[] mn = {1e9f,1e9f,1e9f}, mx = {-1e9f,-1e9f,-1e9f};
            for (float[] a : v) for (int i = 0; i < 3; i++) {
                mn[i] = Math.min(mn[i], a[i]); mx[i] = Math.max(mx[i], a[i]);
            }
            float[] c = {(mn[0]+mx[0])/2, (mn[1]+mx[1])/2, (mn[2]+mx[2])/2};
            maxR = 0.0001f;
            for (float[] a : outP) {
                for (int i = 0; i < 3; i++) a[i] -= c[i];
                maxR = Math.max(maxR, (float) Math.sqrt(a[0]*a[0] + a[1]*a[1] + a[2]*a[2]));
            }
            Mesh m = new Mesh();
            m.positions = buffer(outP);
            m.normals = buffer(outN);
            m.vertexCount = v.size();
            m.triangleCount = outP.size() / 3;
            m.radius = maxR;
            return m;
        }

        private static float f(String s) { return Float.parseFloat(s); }

        private static void addVert(String tok, List<float[]> v, List<float[]> vn,
                                    List<float[]> outP, List<float[]> outN) {
            String[] p = tok.split("/");
            int vi = Integer.parseInt(p[0]);
            if (vi < 0) vi = v.size() + vi + 1;
            float[] a = v.get(vi - 1);
            outP.add(new float[]{a[0], a[1], a[2]});
            float[] n = {0, 1, 0};
            if (p.length >= 3 && !p[2].isEmpty()) {
                int ni = Integer.parseInt(p[2]);
                if (ni < 0) ni = vn.size() + ni + 1;
                if (ni >= 1 && ni <= vn.size()) n = vn.get(ni - 1);
            }
            outN.add(new float[]{n[0], n[1], n[2]});
        }

        private static FloatBuffer buffer(List<float[]> list) {
            ByteBuffer bb = ByteBuffer.allocateDirect(list.size() * 3 * 4);
            bb.order(ByteOrder.nativeOrder());
            FloatBuffer fb = bb.asFloatBuffer();
            for (float[] a : list) fb.put(a);
            fb.position(0);
            return fb;
        }
    }

    // ---------- View + renderer OpenGL ES 2.0 ----------
    static class ViewerView extends GLSurfaceView implements GLSurfaceView.Renderer {
        volatile Mesh mesh;
        volatile boolean autoRotate = true, wireframe = false;
        float rotX = 18f, rotY = -32f, dist = 3.2f, panX = 0f, panY = 0f;
        private float lastX, lastY, lastSpan;
        private int program, aPos, aNorm, uMvp, uModel, uColor, uWire;
        private final float[] proj = new float[16], view = new float[16],
                model = new float[16], mvp = new float[16], tmp = new float[16];

        ViewerView(Activity a) {
            super(a);
            setEGLContextClientVersion(2);
            setRenderer(this);
            setRenderMode(RENDERMODE_CONTINUOUSLY);
        }

        void setMesh(Mesh m) {
            mesh = m;
            dist = 3.2f; panX = 0; panY = 0;
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            if (e.getPointerCount() == 2) {
                float dx = e.getX(0) - e.getX(1), dy = e.getY(0) - e.getY(1);
                float span = (float) Math.sqrt(dx*dx + dy*dy);
                if (e.getActionMasked() == MotionEvent.ACTION_MOVE && lastSpan > 0) {
                    dist = clamp(dist * lastSpan / span, 1.2f, 12f);
                }
                lastSpan = span;
            } else if (e.getActionMasked() == MotionEvent.ACTION_MOVE) {
                rotY += (e.getX() - lastX) * 0.45f;
                rotX = clamp(rotX + (e.getY() - lastY) * 0.45f, -89f, 89f);
                autoRotate = false;
            }
            lastX = e.getX(); lastY = e.getY();
            if (e.getActionMasked() == MotionEvent.ACTION_UP) lastSpan = 0;
            return true;
        }

        private float clamp(float v, float lo, float hi) { return Math.max(lo, Math.min(hi, v)); }

        @Override public void onSurfaceCreated(GL10 gl, EGLConfig cfg) {
            GLES20.glClearColor(0.02f, 0.10f, 0.13f, 1f);
            GLES20.glEnable(GLES20.GL_DEPTH_TEST);
            String vs = "attribute vec3 aPos; attribute vec3 aNorm;"
                + "uniform mat4 uMvp; uniform mat4 uModel; varying vec3 vN;"
                + "void main(){ vN = mat3(uModel) * aNorm;"
                + " gl_Position = uMvp * vec4(aPos,1.0); }";
            String fs = "precision mediump float; varying vec3 vN;"
                + "uniform vec3 uColor; uniform float uWire;"
                + "void main(){ vec3 n = normalize(vN);"
                + " vec3 l = normalize(vec3(0.5,0.8,0.6));"
                + " float d = max(dot(n,l),0.0);"
                + " float amb = 0.32;"
                + " vec3 c = uColor * (amb + 0.85*d);"
                + " if(uWire > 0.5) c = vec3(0.35,0.95,1.0);"
                + " gl_FragColor = vec4(c,1.0); }";
            program = link(compile(GLES20.GL_VERTEX_SHADER, vs),
                           compile(GLES20.GL_FRAGMENT_SHADER, fs));
            aPos = GLES20.glGetAttribLocation(program, "aPos");
            aNorm = GLES20.glGetAttribLocation(program, "aNorm");
            uMvp = GLES20.glGetUniformLocation(program, "uMvp");
            uModel = GLES20.glGetUniformLocation(program, "uModel");
            uColor = GLES20.glGetUniformLocation(program, "uColor");
            uWire = GLES20.glGetUniformLocation(program, "uWire");
        }

        @Override public void onSurfaceChanged(GL10 gl, int w, int h) {
            GLES20.glViewport(0, 0, w, h);
            Matrix.perspectiveM(proj, 0, 45f, (float) w / h, 0.05f, 100f);
        }

        @Override public void onDrawFrame(GL10 gl) {
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);
            Mesh m = mesh;
            if (m == null) return;
            if (autoRotate) rotY += 0.55f;
            Matrix.setLookAtM(view, 0, panX, panY, dist, panX, panY, 0, 0, 1, 0);
            Matrix.setIdentityM(model, 0);
            float s = 1f / m.radius;
            Matrix.scaleM(model, 0, s, s, s);
            Matrix.rotateM(model, 0, rotX, 1, 0, 0);
            Matrix.rotateM(model, 0, rotY, 0, 1, 0);
            Matrix.multiplyMM(tmp, 0, view, 0, model, 0);
            Matrix.multiplyMM(mvp, 0, proj, 0, tmp, 0);
            GLES20.glUseProgram(program);
            GLES20.glUniformMatrix4fv(uMvp, 1, false, mvp, 0);
            GLES20.glUniformMatrix4fv(uModel, 1, false, model, 0);
            GLES20.glUniform3f(uColor, 0.25f, 0.78f, 0.85f);
            GLES20.glUniform1f(uWire, wireframe ? 1f : 0f);
            GLES20.glEnableVertexAttribArray(aPos);
            GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, 0, m.positions);
            GLES20.glEnableVertexAttribArray(aNorm);
            GLES20.glVertexAttribPointer(aNorm, 3, GLES20.GL_FLOAT, false, 0, m.normals);
            GLES20.glDrawArrays(wireframe ? GLES20.GL_LINE_STRIP : GLES20.GL_TRIANGLES,
                    0, m.triangleCount * 3);
            GLES20.glDisableVertexAttribArray(aPos);
            GLES20.glDisableVertexAttribArray(aNorm);
        }

        private int compile(int type, String src) {
            int sh = GLES20.glCreateShader(type);
            GLES20.glShaderSource(sh, src);
            GLES20.glCompileShader(sh);
            return sh;
        }

        private int link(int vs, int fs) {
            int p = GLES20.glCreateProgram();
            GLES20.glAttachShader(p, vs);
            GLES20.glAttachShader(p, fs);
            GLES20.glLinkProgram(p);
            return p;
        }
    }
}
