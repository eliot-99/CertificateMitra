package com.certificatemintra.app;
import android.graphics.Bitmap;
import org.junit.Test; import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner; import org.robolectric.annotation.GraphicsMode; import org.robolectric.annotation.Config;
import java.io.*;
@RunWith(RobolectricTestRunner.class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(sdk=34)
public class PlaceTest {
  @Test public void places() throws Exception {
    String[] styles={"rosette","medal","shield","laurel"};
    for(int rank=1;rank<=3;rank++) for(String st:styles){
      File bf=new File("/home/hatch/workspace/certificatemintra-app/native/assets/place-"+rank+"-"+st+".png");
      File sf=new File("/home/hatch/workspace/certificatemintra-app/native/assets/place-"+rank+"-"+st+".svg");
      if(!bf.exists()||bf.length()<5000) throw new AssertionError("missing badge png "+bf);
      if(!sf.exists()||sf.length()<400) throw new AssertionError("missing badge svg "+sf);
      Bitmap badge=android.graphics.BitmapFactory.decodeFile(bf.getPath());
      if(badge==null||badge.getWidth()!=1024) throw new AssertionError("badge decode "+bf);
      CertData d=new CertData(); d.setOrg("Institute of Excellence"); d.setRecipient("Aarav Sharma");
      d.setCourse("Advanced Python Programming"); d.setAchievement("Completed with Distinction");
      d.setPosition(String.valueOf(rank));
      int ti=(rank-1)*4+java.util.Arrays.asList(styles).indexOf(st);
      Bitmap out=CertRenderer.INSTANCE.render(d,Templates.INSTANCE.getAll().get(ti%40),null,null,null,0,null,1754,1240,badge);
      File f=new File("/home/hatch/workspace/certificatemintra-app/qa/place-v6/place-"+rank+"-"+st+".png");
      f.getParentFile().mkdirs();
      try(FileOutputStream o=new FileOutputStream(f)){out.compress(Bitmap.CompressFormat.PNG,100,o);}
      // position pill top-right must differ from no-position render
      CertData d2=new CertData(); d2.setPosition("");
      Bitmap plain=CertRenderer.INSTANCE.render(d2,Templates.INSTANCE.getAll().get(0),null,null,null,0,null,876,620,null);
      CertData d3=new CertData(); d3.setPosition(String.valueOf(rank));
      Bitmap withP=CertRenderer.INSTANCE.render(d3,Templates.INSTANCE.getAll().get(0),null,null,null,0,null,876,620,null);
      long diff=0; for(int y=40;y<110;y+=3) for(int x=650;x<860;x+=3)
        if(plain.getPixel(x,y)!=withP.getPixel(x,y)) diff++;
      if(diff<50) throw new AssertionError("position pill not drawn rank "+rank+" diff="+diff);
    }
    if(!CertRenderer.INSTANCE.positionLabel("1").equals("1ST PLACE")) throw new AssertionError("label1");
    if(!CertRenderer.INSTANCE.positionLabel("second").equals("2ND PLACE")) throw new AssertionError("label2");
    if(CertRenderer.INSTANCE.positionRank("3rd")!=3) throw new AssertionError("rank3");
    // batch demo carries position+badge
    File x=new File("/home/hatch/workspace/certificatemintra-app/native/assets/CertificateMitra-demo-batch.xlsx");
    java.util.List<java.util.Map<String,String>> rows=BatchParser.INSTANCE.parse(new FileInputStream(x),x.getName());
    if(rows.size()!=3) throw new AssertionError("demo rows "+rows.size());
    if(!"1".equals(rows.get(0).get("position"))||!"rosette".equals(rows.get(0).get("badge")))
      throw new AssertionError("demo position/badge "+rows.get(0));
    if(!"3".equals(rows.get(2).get("position"))) throw new AssertionError("demo row3 "+rows.get(2));
    File c=new File("/home/hatch/workspace/certificatemintra-app/native/assets/CertificateMitra-demo-batch.csv");
    java.util.List<java.util.Map<String,String>> crows=BatchParser.INSTANCE.parse(new FileInputStream(c),c.getName());
    if(!"2".equals(crows.get(1).get("position"))||!"medal".equals(crows.get(1).get("badge")))
      throw new AssertionError("csv position/badge "+crows.get(1));
    System.out.println("PlaceTest PASS 12 badges + pill + demo position/badge");
  }
}
