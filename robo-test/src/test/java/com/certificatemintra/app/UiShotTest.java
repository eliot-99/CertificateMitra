package com.certificatemintra.app;
import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ScrollView;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.*;

@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w390dp-h844dp-xhdpi")
public class UiShotTest {
  static final String OUT = "/home/hatch/workspace/certificatemintra-app/qa/ui-v50/";
  Activity a;

  View find(View v, String desc) {
    if (desc.equals(String.valueOf(v.getContentDescription()))) return v;
    if (v instanceof ViewGroup) {
      ViewGroup g = (ViewGroup) v;
      for (int i = 0; i < g.getChildCount(); i++) {
        View r = find(g.getChildAt(i), desc);
        if (r != null) return r;
      }
    }
    return null;
  }
  ScrollView visibleScroll(View v) {
    if (v instanceof ScrollView && v.getVisibility() == View.VISIBLE
        && v.getWidth() > 0 && v.getHeight() > 200) {
      boolean shown = true;
      View cur = v;
      while (cur != null) {
        if (cur.getVisibility() != View.VISIBLE) { shown = false; break; }
        Object par = cur.getParent();
        cur = (par instanceof View) ? (View) par : null;
      }
      if (shown) return (ScrollView) v;
    }
    if (v instanceof ViewGroup) {
      ViewGroup g = (ViewGroup) v;
      for (int i = 0; i < g.getChildCount(); i++) {
        ScrollView r = visibleScroll(g.getChildAt(i));
        if (r != null) return r;
      }
    }
    return null;
  }
  View root() {
    return ((ViewGroup) a.findViewById(android.R.id.content)).getChildAt(0);
  }
  void layout() {
    View r = root();
    int w = 780, h = 1688; // 390x844 dp at xhdpi
    r.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
              View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
    r.layout(0, 0, w, h);
  }
  void shot(String name) throws Exception {
    org.robolectric.shadows.ShadowLooper.idleMainLooper();
    layout();
    Bitmap b = Bitmap.createBitmap(780, 1688, Bitmap.Config.ARGB_8888);
    root().draw(new Canvas(b));
    File f = new File(OUT + name + ".png");
    try (FileOutputStream o = new FileOutputStream(f)) {
      b.compress(Bitmap.CompressFormat.PNG, 100, o);
    }
    System.out.println(name + " " + f.length());
  }
  void nav(String desc) {
    View v = find(root(), desc);
    if (v == null) throw new AssertionError("missing " + desc);
    v.performClick();
    org.robolectric.shadows.ShadowLooper.idleMainLooper();
    layout();
  }
  void scrollBy(int px) {
    ScrollView sv = visibleScroll(root());
    if (sv != null) { sv.scrollTo(0, px); layout(); }
    else System.out.println("no scrollview found");
  }

  @Test public void shootUi() throws Exception {
    // make native/assets visible to AssetManager (badges + demo files)
    try {
      Method m = android.content.res.AssetManager.class
          .getDeclaredMethod("addAssetPath", String.class);
      m.setAccessible(true);
      m.invoke(RuntimeEnvironment.getApplication().getAssets(),
          "/tmp/cm-assets.zip");
    } catch (Exception e) { System.out.println("addAssetPath failed: " + e); }

    a = Robolectric.buildActivity(MainActivity.class).create().start().resume().get();
    layout();
    shot("00-splash");
    org.robolectric.shadows.ShadowLooper.idleMainLooper(2, java.util.concurrent.TimeUnit.SECONDS);
    layout();
    shot("01-home");
    scrollBy(1250); shot("02-home-scroll");
    scrollBy(2500); shot("02b-home-bottom");
    nav("nav-templates"); shot("03-templates");
    scrollBy(1100); shot("04-templates-scroll");
    nav("nav-editor"); shot("05-editor");
    scrollBy(2350); shot("06-editor-design");
    scrollBy(3450); shot("07-editor-uploads");
    // background image state: inject generated photo, rebuild controls, shoot
    Bitmap bgImg = Bitmap.createBitmap(900, 640, Bitmap.Config.ARGB_8888);
    Canvas bc2 = new Canvas(bgImg);
    android.graphics.Paint bp2 = new android.graphics.Paint();
    bp2.setShader(new android.graphics.LinearGradient(0,0,900,640,0xFF0E7C86,0xFFF59E0B,android.graphics.Shader.TileMode.CLAMP));
    bc2.drawRect(0,0,900,640,bp2); bp2.setShader(null); bp2.setColor(0xFFFFFFFF); bc2.drawRect(0,0,900,80,bp2); bp2.setColor(0xFF111827); bc2.drawRect(0,560,900,640,bp2); // rectangular bands, no circle
    Field fbg = MainActivity.class.getDeclaredField("bgImage"); fbg.setAccessible(true); fbg.set(a, bgImg);
    Field fbn = MainActivity.class.getDeclaredField("bgName"); fbn.setAccessible(true); fbn.set(a, "campus-photo.jpg");
    Field fbo = MainActivity.class.getDeclaredField("bgOpacity"); fbo.setAccessible(true); fbo.setFloat(a, 0.35f);
    Field ffx = MainActivity.class.getDeclaredField("bgFocalX"); ffx.setAccessible(true); ffx.setFloat(a, 0.18f);
    Field ffy = MainActivity.class.getDeclaredField("bgFocalY"); ffy.setAccessible(true); ffy.setFloat(a, 0.82f);
    Field fz = MainActivity.class.getDeclaredField("bgZoom"); fz.setAccessible(true); fz.setFloat(a, 1.7f);
    // two organization logos via LogoItem reflection
    Bitmap logoBmp = android.graphics.BitmapFactory.decodeFile("/home/hatch/workspace/certificatemintra-app/native/assets/logo-mark.png");
    Class<?> logoItemCls = Class.forName("com.certificatemintra.app.MainActivity$LogoItem");
    java.lang.reflect.Constructor<?> lc = logoItemCls.getDeclaredConstructor(Bitmap.class,String.class,float.class,float.class,float.class,boolean.class);
    lc.setAccessible(true);
    Field flogos = MainActivity.class.getDeclaredField("logos"); flogos.setAccessible(true);
    java.util.List logos = (java.util.List) flogos.get(a);
    logos.add(lc.newInstance(logoBmp,"institute-logo.png",0.16f,0.11f,0.13f,true));
    logos.add(lc.newInstance(logoBmp,"partner-logo.png",0.84f,0.11f,0.13f,true));
    Method rup = MainActivity.class.getDeclaredMethod("rebuildUploads"); rup.setAccessible(true); rup.invoke(a);
    Method rbg = MainActivity.class.getDeclaredMethod("rebuildBgControls"); rbg.setAccessible(true); rbg.invoke(a);
    Method rp = MainActivity.class.getDeclaredMethod("refreshPreview"); rp.setAccessible(true); rp.invoke(a);
    scrollBy(0); shot("07b-editor-bg-preview");
    scrollBy(3550); shot("07c-editor-bg-controls");
    scrollBy(4300); shot("07c2-editor-bg-position");
    scrollBy(5750); shot("07d-editor-uploads");
    scrollBy(6350); shot("07e-editor-logo-controls");
    scrollBy(9000); shot("07f-editor-v4");
    nav("nav-more"); shot("08b-more");
    scrollBy(1400); shot("08c-more-scroll");
    nav("nav-batch"); shot("08-batch");
    scrollBy(1300); shot("09-batch-scroll");

    // loaded batch state via reflection (UI-only verification)
    List<Map<String,String>> rows = new ArrayList<>();
    String[][] data = {
      {"Aarav Sharma","Advanced Python","CM-2026-001","16 December 2026"},
      {"Priya Nair","Data Science Bootcamp","CM-2026-002","16 December 2026"},
      {"Rohan Mehta","Web Development","CM-2026-003","17 December 2026"},
      {"Sneha Kulkarni","UI Design Basics","CM-2026-004","17 December 2026"}};
    for (String[] d : data) {
      Map<String,String> r = new HashMap<>();
      r.put("name", d[0]); r.put("course", d[1]);
      r.put("certificate_id", d[2]); r.put("date", d[3]);
      rows.add(r);
    }
    Field fr = MainActivity.class.getDeclaredField("batchRows");
    fr.setAccessible(true); fr.set(a, rows);
    Field fn = MainActivity.class.getDeclaredField("batchFileName");
    fn.setAccessible(true); fn.set(a, "students-december.xlsx");
    Method rb = MainActivity.class.getDeclaredMethod("rebuildBatch");
    rb.setAccessible(true); rb.invoke(a);
    scrollBy(1150); shot("10-batch-loaded");
    scrollBy(2600); shot("11-batch-actions");
  }
}
