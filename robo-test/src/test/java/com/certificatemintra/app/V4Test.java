package com.certificatemintra.app;
import android.graphics.*;
import org.junit.Test; import org.junit.runner.RunWith;
import org.robolectric.Robolectric; import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.GraphicsMode; import org.robolectric.annotation.Config;
import java.io.*; import java.lang.reflect.*; import java.util.*;
@RunWith(RobolectricTestRunner.class) @GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk=34, qualifiers="w390dp-h844dp-xhdpi")
public class V4Test {
  static long hash(Bitmap b){long h=146959;for(int y=0;y<b.getHeight();y+=5)for(int x=0;x<b.getWidth();x+=5){h=(h^b.getPixel(x,y))*1099511628211L;}return h;}
  static void assertTrue(boolean c,String m){if(!c)throw new AssertionError(m);}
  static Method m(Object o,String n,Class<?>...t)throws Exception{Method x=o.getClass().getDeclaredMethod(n,t);x.setAccessible(true);return x;}
  static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}

  @Test public void v4Features()throws Exception{
    // QR encoder structure + capacity
    boolean[][] qr=QrCode.INSTANCE.encode("CERTIFICATEMITRA VERIFY\nID: CM-2026-001\nName: Test");
    assertTrue(qr.length>=21 && qr.length==qr[0].length,"qr square");
    assertTrue(qr[0][0]&&qr[0][6]&&qr[6][0]&&!qr[1][1],"finder pattern");
    boolean[][] big=QrCode.INSTANCE.encode("x".repeat(500));
    assertTrue(big.length==57,"v10 for long payload "+big.length);
    // renderer extras change pixels: QR, watermark text+image, expiry, adjust, custom font
    CertData d=new CertData();
    Bitmap base=CertRenderer.INSTANCE.render(d,Templates.INSTANCE.getAll().get(0),null,null,null,0,null,876,620,null);
    RenderOptions qrOpt=new RenderOptions("CERTIFICATEMITRA VERIFY\nID: CM-2026-001\nName: Aarav Sharma\nCheck: ABCD1234","",null,0.14f,null,Collections.emptyMap(),"");
    Bitmap withQr=CertRenderer.INSTANCE.render(d,Templates.INSTANCE.getAll().get(0),null,null,null,0,null,876,620,null,null,0f,Collections.emptyList(),new BgTransform(),qrOpt);
    assertTrue(hash(base)!=hash(withQr),"qr changes render");
    // QR bottom-right has dark modules
    int dark=0; for(int y=500;y<620;y++)for(int x=700;x<876;x++) if(withQr.getPixel(x,y)==0xFF111111)dark++;
    assertTrue(dark>200,"qr dark modules "+dark);
    Bitmap wmImg=Bitmap.createBitmap(200,200,Bitmap.Config.ARGB_8888); new Canvas(wmImg).drawColor(0xFFFF0000);
    RenderOptions wm=new RenderOptions(null,"ORIGINAL",wmImg,0.3f,Typeface.create(Typeface.MONOSPACE,Typeface.BOLD),
      Map.of("recipient",new FieldAdjust(0.05f,-0.03f,1.4f)),"31 December 2027");
    Bitmap withWm=CertRenderer.INSTANCE.render(d,Templates.INSTANCE.getAll().get(0),null,null,null,0,null,876,620,null,null,0f,Collections.emptyList(),new BgTransform(),wm);
    assertTrue(hash(base)!=hash(withWm),"watermark/adjust/expiry/font changes render");
    // Bengali + Hindi font styles render distinct from serif
    CertData bn=new CertData("প্রতিষ্ঠান","সার্টিফিকেট","সপ্তর্ষি ঘোষ","কোর্স","সম্পন্ন","অভিনন্দন","১৬ ডিসেম্বর ২০২৬","CM-1","পরিচালক","Director","","","");
    CertData hi=new CertData("संस्थान","प्रमाणपत्र","सप्तर्षि घोष","कोर्स","पूर्ण","बधाई","16 दिसंबर 2026","CM-2","निदेशक","Director","","","");
    Bitmap bBn=CertRenderer.INSTANCE.render(bn,Templates.INSTANCE.getAll().get(0),null,null,null,4,null,876,620,null);
    Bitmap bHi=CertRenderer.INSTANCE.render(hi,Templates.INSTANCE.getAll().get(0),null,null,null,5,null,876,620,null);
    assertTrue(hash(bBn)!=hash(bHi),"bengali vs hindi render");
    // parser new columns + warnings + caps
    String csv="name,email,template,logo,expiry_date\nA,a@x.com,Royal Navy,1,31 Dec 2027\nB,,12,none,\n";
    List<Map<String,String>> rows=BatchParser.INSTANCE.parse(new ByteArrayInputStream(csv.getBytes("UTF-8")),"a.csv");
    assertTrue("Royal Navy".equals(rows.get(0).get("template"))&&"a@x.com".equals(rows.get(0).get("email")),"new columns "+rows);
    try{BatchParser.INSTANCE.parse(new ByteArrayInputStream("name\n\"unclosed".getBytes("UTF-8")),"a.csv");throw new AssertionError("unclosed accepted");}
    catch(IllegalArgumentException e){assertTrue(e.getMessage().contains("unclosed"),"unclosed msg");}
    try{BatchParser.INSTANCE.readCapped(new ByteArrayInputStream(new byte[2048]),1024);throw new AssertionError("cap");}
    catch(IllegalArgumentException e){}

    // Activity-level: profiles, history, verify, backup, undo, auto-id, duplicates
    try{Method am=android.content.res.AssetManager.class.getDeclaredMethod("addAssetPath",String.class);
      am.setAccessible(true);am.invoke(RuntimeEnvironment.getApplication().getAssets(),"/tmp/cm-assets.zip");}catch(Exception e){}
    MainActivity a=Robolectric.buildActivity(MainActivity.class).create().start().resume().get();
    org.robolectric.shadows.ShadowLooper.idleMainLooper();
    String id1=(String)m(a,"nextAutoId").invoke(a);
    String id2=(String)m(a,"nextAutoId").invoke(a);
    assertTrue(!id1.equals(id2),"auto id sequence "+id1+" "+id2);
    // batch items: blank ids unique, per-row template/logo/email
    List<Map<String,String>> brows=new ArrayList<>();
    for(String[] r:new String[][]{{"A","","Royal Navy","a@x.com"},{"B","","12",""},{"A","DUP-1","",""}}){
      Map<String,String> map=new HashMap<>();map.put("name",r[0]);map.put("certificate_id",r[1]);
      map.put("template",r[2]);map.put("email",r[3]);brows.add(map);}
    Field fb=MainActivity.class.getDeclaredField("batchRows");fb.setAccessible(true);fb.set(a,brows);
    List<?> items=(List<?>)m(a,"batchItems").invoke(a);
    assertTrue(items.size()==3,"batch items");
    Set<String> ids=new HashSet<>();
    for(Object it:items){Object data=m(it,"getData").invoke(it);ids.add((String)m(data,"getCertId").invoke(data));}
    assertTrue(ids.size()==3,"unique blank ids "+ids);
    assertTrue((Integer)m(items.get(0),"getTemplateIdx").invoke(items.get(0))==1,"per-row template name");
    assertTrue((Integer)m(items.get(1),"getTemplateIdx").invoke(items.get(1))==11,"per-row template number");
    String dup=(String)m(a,"duplicateSummary").invoke(a);
    assertTrue(dup.contains("duplicate name"),"duplicate warning: "+dup);
    // profile save/load
    m(a,"saveProfile",String.class).invoke(a,"Test Institute");
    List<?> profiles=(List<?>)m(a,"listProfiles").invoke(a);
    assertTrue(profiles.size()>=1,"profile saved");
    m(a,"loadProfile",org.json.JSONObject.class).invoke(a,profiles.get(0));
    // history + verify (async record)
    Object item=items.get(0);
    m(a,"recordHistory",List.class).invoke(a,List.of(item));
    Thread.sleep(1500);
    Object data0=m(item,"getData").invoke(item);
    String certId=(String)m(data0,"getCertId").invoke(data0);
    String verdict=(String)m(a,"verifyInput",String.class).invoke(a,certId);
    assertTrue(verdict.contains("VERIFIED"),"verify history: "+verdict);
    String payload=(String)m(a,"qrPayload",CertData.class).invoke(a,data0);
    String verdict2=(String)m(a,"verifyInput",String.class).invoke(a,payload);
    assertTrue(verdict2.contains("VERIFIED")&&verdict2.contains("MATCHES"),"verify qr: "+verdict2);
    String tampered=payload.replace("Name: A","Name: Z");
    String verdict3=(String)m(a,"verifyInput",String.class).invoke(a,tampered);
    assertTrue(verdict3.contains("TAMPERED"),"tamper detected: "+verdict3);
    // backup export/import roundtrip via JSON construction path
    m(a,"importBackup",byte[].class).invoke(a,
      ("{\"app\":\"CertificateMitra\",\"version\":4,\"idSeq\":99,\"profiles\":[],\"history\":[]}").getBytes("UTF-8"));
    // undo/redo state capture
    String state=(String)m(a,"captureStateJson").invoke(a);
    assertTrue(state.contains("templateIdx")&&state.contains("qrEnabled"),"state json");
    m(a,"applyStateJson",String.class).invoke(a,state);
    // dark mode pref + more screen exists
    assertTrue(field(a,"screens")!=null,"screens");
    System.out.println("V4 OK qr="+qr.length+" ids="+ids+" verdict="+verdict.lines().findFirst().orElse(""));
  }
}
