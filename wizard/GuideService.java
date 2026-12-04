package kz.pdd.assistant;

import android.accessibilityservice.AccessibilityService;
import android.content.SharedPreferences;
import android.graphics.*;
import android.hardware.HardwareBuffer;
import android.os.*;
import android.view.*;
import android.view.accessibility.*;
import android.widget.*;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.*;
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions;
import org.json.*;
import java.util.*;
import java.util.regex.Pattern;

public class GuideService extends AccessibilityService {
 static final String PDD=VersionGate.PACKAGE;
 // Prevent screenshot analysis on authentication, financial and personal-data forms.
 static final Pattern PRIVATE=Pattern.compile("(?i)(验证码|支付密码|银行卡|安全码|身份证|输入密码|短信验证|cvv|cvc|verification code|one.time password|card number|bank cards|credit/debit card|pay now|payment password|password|sign in|log in|phone number|iin|手机号|手机号码|收货人|详细地址|recipient|detailed address|consignee)");
 final Handler handler=new Handler(Looper.getMainLooper());
 WindowManager wm; GuideData data; SharedPreferences prefs; MarkView marker; LinearLayout panel;
 TextView title, instruction, status; Button done, scan, pause; TextRecognizer ocr;
 boolean paused,busy,top,seen,finished,dirty=true; int generation,activeScenario=-1,activeStep=-1,seenWindow=-1;
 long session=-1,lastScan,lastSeen,clickTime; String clickLabel="",pendingKey=""; int pendingCount=0; Snapshot cachedOcr; long cachedAt; int cachedWindow=-1;
 final Runnable tick=new Runnable(){public void run(){try{refresh();}catch(RuntimeException e){hide();}handler.postDelayed(this,500);}};
 static class Label { final Rect rect; final String text; Label(Rect r,String t){rect=new Rect(r);text=t;} }
 static class Snapshot { final List<Label> labels=new ArrayList<>(); boolean secret=false; }
 @Override protected void onServiceConnected(){wm=getSystemService(WindowManager.class);data=new GuideData(this);prefs=getSharedPreferences("guide",0);ocr=TextRecognition.getClient(new ChineseTextRecognizerOptions.Builder().build());handler.post(tick);}
 @Override public void onAccessibilityEvent(AccessibilityEvent e){
  if(!PDD.contentEquals(e.getPackageName()==null?"":e.getPackageName()))return;
  dirty=true;
  if(e.getEventType()==AccessibilityEvent.TYPE_VIEW_CLICKED&&seen&&!privateStep()){String label=e.getContentDescription()==null?"":e.getContentDescription().toString();for(CharSequence q:e.getText())if(q!=null&&matches(q.toString(),current()))label=q.toString();if(matches(label,current())){clickLabel=label;clickTime=SystemClock.elapsedRealtime();}}
  if(e.getEventType()==AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED||e.getEventType()==AccessibilityEvent.TYPE_VIEW_SCROLLED){generation++;cachedOcr=null;if(marker!=null)marker.set(null,"");}
 }
 @Override public void onInterrupt(){hide();}
 int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
 int scenario(){return Math.max(0,Math.min(prefs.getInt("scenario",0),data.names().length-1));}
 JSONArray steps(){return data.steps(scenario());}
 int step(){return Math.max(0,Math.min(prefs.getInt("step",0),steps().length()-1));}
 JSONObject current(){return steps().optJSONObject(step());}
 AccessibilityNodeInfo root(){AccessibilityNodeInfo n=getRootInActiveWindow();return n!=null&&PDD.contentEquals(n.getPackageName()==null?"":n.getPackageName())?n:null;}
 boolean active(){return prefs.getBoolean("enabled",false)&&VersionGate.compatible(this)&&root()!=null;}
 boolean matches(String text,JSONObject st){if(st==null||text==null)return false;JSONArray a=st.optJSONArray("anchors");if(a==null)return false;for(int i=0;i<a.length();i++)if(LabelMatch.same(text,a.optString(i)))return true;return false;}
 boolean known(String text){if(text==null||text.length()>150)return false;return matches(text,current())||matches(text,steps().optJSONObject(step()+1))||contextLabel(text,current())||contextLabel(text,steps().optJSONObject(step()+1));}
 boolean contextLabel(String t,JSONObject st){JSONArray a=st==null?null:st.optJSONArray("context");if(a!=null)for(int i=0;i<a.length();i++)if(LabelMatch.same(t,a.optString(i)))return true;return false;}
 void add(Snapshot s,Rect r,String text){if(text==null||r==null||r.isEmpty()||!known(text))return;for(Label l:s.labels)if(LabelMatch.same(l.text,text)&&Math.abs(l.rect.centerX()-r.centerX())<dp(30)&&Math.abs(l.rect.centerY()-r.centerY())<dp(24))return;s.labels.add(new Label(r,text));}
 void visit(AccessibilityNodeInfo n,Snapshot s,int depth,int[] count){
  if(n==null||depth>40||count[0]++>2500||!n.isVisibleToUser())return;
  if(n.isPassword()){s.secret=true;return;}
  // Never read the value of editable fields. Only the static hint and noneditable labels.
  String hint=n.getHintText()==null?"":n.getHintText().toString();Rect r=new Rect();n.getBoundsInScreen(r);
  if(PRIVATE.matcher(hint).find())s.secret=true;add(s,r,hint);
  if(!n.isEditable()){
   String text=n.getText()==null?"":n.getText().toString();String desc=n.getContentDescription()==null?"":n.getContentDescription().toString();
   if(PRIVATE.matcher(text).find()||PRIVATE.matcher(desc).find())s.secret=true;
   add(s,r,text);add(s,r,desc);
  }
  for(int i=0;i<n.getChildCount();i++)visit(n.getChild(i),s,depth+1,count);
 }
 Snapshot nodes(AccessibilityNodeInfo root){Snapshot s=new Snapshot();visit(root,s,0,new int[]{0});return s;}
 boolean contextOk(Snapshot s,JSONObject st){JSONArray a=st.optJSONArray("context");if(a==null||a.length()==0)return true;for(Label l:s.labels)if(contextLabel(l.text,st))return true;return false;}
 List<Label> targets(Snapshot s,JSONObject st){List<Label> out=new ArrayList<>();if(st==null||!contextOk(s,st))return out;for(Label l:s.labels)if(matches(l.text,st)){boolean dup=false;for(Label z:out)if(Math.abs(z.rect.centerX()-l.rect.centerX())<dp(30)&&Math.abs(z.rect.centerY()-l.rect.centerY())<dp(24)){dup=true;break;}if(!dup)out.add(l);}return out;}
 boolean privateStep(){return current().optBoolean("private")||current().optBoolean("manual");}
 void resetEvidence(){cachedOcr=null;seen=false;seenWindow=-1;lastSeen=0;clickTime=0;clickLabel="";pendingKey="";pendingCount=0;dirty=true;generation++;}
 void ensure(){
  if(panel!=null)return;
  marker=new MarkView();WindowManager.LayoutParams full=new WindowManager.LayoutParams(-1,-1,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE|WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT);full.gravity=Gravity.TOP|Gravity.LEFT;wm.addView(marker,full);
  panel=new LinearLayout(this);panel.setOrientation(1);panel.setPadding(dp(12),dp(7),dp(12),dp(5));panel.setBackgroundColor(0xf51c2938);
  title=new TextView(this);title.setTextColor(0xff8ee8b4);title.setTextSize(12);panel.addView(title);
  instruction=new TextView(this);instruction.setTextColor(Color.WHITE);instruction.setTextSize(15);panel.addView(instruction);
  status=new TextView(this);status.setTextSize(11);status.setTextColor(0xffc7d9e8);panel.addView(status);
  LinearLayout buttons=new LinearLayout(this);panel.addView(buttons);
  Button back=button(buttons,"‹",1);back.setOnClickListener(v->move(-1));
  done=button(buttons,"Готово ›",2);done.setOnClickListener(v->move(1));
  scan=button(buttons,"Найти",1.5f);scan.setOnClickListener(v->{paused=false;dirty=true;refresh();});
  pause=button(buttons,"Пауза",1.5f);pause.setOnClickListener(v->{paused=!paused;generation++;if(paused){marker.set(null,"");status.setText("Анализ приостановлен.");}else{dirty=true;refresh();}pause.setText(paused?"Пуск":"Пауза");});
  Button pos=button(buttons,"↕",1);pos.setOnClickListener(v->position(!top));
  WindowManager.LayoutParams lp=new WindowManager.LayoutParams(-1,-2,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);lp.gravity=top?Gravity.TOP:Gravity.BOTTOM;wm.addView(panel,lp);
 }
 Button button(LinearLayout row,String text,float weight){Button b=new Button(this);b.setText(text);b.setTextSize(11);b.setMinWidth(0);b.setMinimumWidth(0);b.setPadding(0,0,0,0);row.addView(b,new LinearLayout.LayoutParams(0,dp(40),weight));return b;}
 void position(boolean t){if(panel==null||top==t)return;top=t;WindowManager.LayoutParams lp=(WindowManager.LayoutParams)panel.getLayoutParams();lp.gravity=top?Gravity.TOP:Gravity.BOTTOM;wm.updateViewLayout(panel,lp);}
 void move(int delta){
  if(panel==null)return;
  if(finished&&delta>0){prefs.edit().putBoolean("enabled",false).apply();hide();return;}
  int n=step()+delta;if(n<0)return;
  if(n>=steps().length()){finished=true;resetEvidence();marker.set(null,"");render();return;}
  finished=false;prefs.edit().putInt("step",n).apply();activeStep=n;resetEvidence();marker.set(null,"");render();refresh();
 }
 void render(){
  if(panel==null)return;
  title.setText(data.scenario(scenario()).optString("name")+"  •  "+(step()+1)+" / "+steps().length());
  instruction.setText(finished?"Сценарий завершён. Проверьте результат в Pinduoduo.":current().optString("hint"));
  done.setText(finished?"Закрыть":"Готово ›");
  pause.setText(paused?"Пуск":"Пауза");scan.setEnabled(!finished);
 }
 void refresh(){
  if(!active()){hide();return;}
  AccessibilityNodeInfo r=root();if(r==null)return;
  long nextSession=prefs.getLong("session",0);
  if(nextSession!=session||activeScenario!=scenario()||activeStep!=step()){session=nextSession;activeScenario=scenario();activeStep=step();finished=false;paused=false;resetEvidence();}
  ensure();render();if(finished){status.setText("Все шаги сценария пройдены.");return;}if(paused)return;
  Snapshot s=nodes(r);if(!s.secret&&!privateStep()&&cachedOcr!=null&&cachedWindow==r.getWindowId()&&SystemClock.elapsedRealtime()-cachedAt<1800){for(Label l:cachedOcr.labels)add(s,l.rect,l.text);}boolean moved=evaluate(s,r.getWindowId());if(moved)return;
  if(!busy&&!privateStep()&&!s.secret&&(dirty||SystemClock.elapsedRealtime()-lastScan>2500)&&SystemClock.elapsedRealtime()-lastScan>1300){capture(r,s);}
 }
 boolean evaluate(Snapshot s,int window){
  JSONObject st=current(),next=steps().optJSONObject(step()+1);
  List<Label> now=targets(s,st),later=targets(s,next);
  long time=SystemClock.elapsedRealtime();boolean auto=prefs.getBoolean("auto",true)&&st.optBoolean("advance")&&!privateStep();
  // Only advance if the current target was observed and a different next target has appeared.
  boolean clicked=clickTime>=lastSeen&&clickTime>0&&time-clickTime<12000&&matches(clickLabel,st);
  boolean evidence=auto&&seen&&later.size()==1&&(now.isEmpty()||clicked)&&!matches(later.get(0).text,st);
  if(evidence){
   String key=step()+":"+LabelMatch.normalize(later.get(0).text)+":"+window;
   if(key.equals(pendingKey))pendingCount++;else{pendingKey=key;pendingCount=1;}
   if(pendingCount>=2){move(1);return true;}
  }else{pendingCount=0;pendingKey="";}
  if(now.size()==1){Label l=now.get(0);if(!seen){seen=true;lastSeen=time;seenWindow=window;}marker.set(l.rect,st.optBoolean("manual")?"ЗДЕСЬ":"НАЖМИТЕ");int[] pos=new int[2];panel.getLocationOnScreen(pos);Rect pr=new Rect(pos[0],pos[1],pos[0]+panel.getWidth(),pos[1]+panel.getHeight());if(panel.getHeight()>0&&Rect.intersects(pr,l.rect))position(!top);
   status.setText(privateStep()||s.secret?"Выделено поле/действие. Введите данные сами; затем «Готово».":"Нужный элемент найден. Нажмите на него. Следующий экран будет проверен.");
  }else{
   marker.set(null,"");JSONArray anchors=st.optJSONArray("anchors");
   if(anchors==null||anchors.length()==0)status.setText("Выполните действие по подсказке и нажмите «Готово».");
   else if(now.size()>1)status.setText("Найдено несколько вариантов. Сверьте с подсказкой; автоматического выбора нет.");
   else if(s.secret||privateStep())status.setText("Защищённый/ручной шаг: снимок не выполняется. Найдите указанное поле и нажмите «Готово» после ввода.");
   else if(later.size()==1)status.setText("Виден элемент следующего шага. Если текущий уже выполнен, нажмите «Готово».");
   else status.setText("Ищу нужный элемент. При необходимости прокрутите экран или вернитесь к указанному разделу.");
  }
  return false;
 }
 void capture(AccessibilityNodeInfo r,Snapshot initial){
  final int token=++generation,win=r.getWindowId();Rect origin=new Rect();r.getBoundsInScreen(origin);for(AccessibilityWindowInfo w:getWindows())if(w.getId()==win){w.getBoundsInScreen(origin);break;}busy=true;dirty=false;lastScan=SystemClock.elapsedRealtime();
  try{takeScreenshotOfWindow(win,getMainExecutor(),new TakeScreenshotCallback(){
   public void onFailure(int code){busy=false;if(valid(token,win))status.setText("Снимок недоступен. Используйте выделенные элементы или текст шага.");}
   public void onSuccess(ScreenshotResult shot){Bitmap b=null;try(HardwareBuffer buf=shot.getHardwareBuffer()){if(!valid(token,win)){busy=false;return;}Bitmap hw=Bitmap.wrapHardwareBuffer(buf,shot.getColorSpace());if(hw!=null){b=hw.copy(Bitmap.Config.ARGB_8888,false);hw.recycle();}}catch(RuntimeException ignored){}if(b==null){busy=false;return;}
    final Bitmap image=b;ocr.process(InputImage.fromBitmap(image,0)).addOnSuccessListener(t->{try{if(!valid(token,win))return;if(PRIVATE.matcher(t.getText()).find()){status.setText("Обнаружен чувствительный экран: снимок не используется. Следуйте подсказке вручную.");return;}Snapshot merged=nodes(root());if(merged.secret)return;for(Text.TextBlock block:t.getTextBlocks())for(Text.Line line:block.getLines()){Rect q=line.getBoundingBox();if(q!=null){Rect rr=new Rect(q);rr.offset(origin.left,origin.top);add(merged,rr,line.getText());}}cachedOcr=merged;cachedAt=SystemClock.elapsedRealtime();cachedWindow=win;evaluate(merged,win);}finally{image.recycle();busy=false;}}).addOnFailureListener(e->{image.recycle();busy=false;});
   }
  });}catch(RuntimeException e){busy=false;}
 }
 boolean valid(int token,int win){AccessibilityNodeInfo r=root();return token==generation&&panel!=null&&!paused&&!finished&&active()&&!privateStep()&&r!=null&&r.getWindowId()==win&&!nodes(r).secret;}
 void hide(){cachedOcr=null;generation++;if(panel!=null){try{wm.removeView(panel);}catch(Exception ignored){}panel=null;}if(marker!=null){try{wm.removeView(marker);}catch(Exception ignored){}marker=null;}dirty=true;}
 @Override public void onDestroy(){handler.removeCallbacksAndMessages(null);hide();if(ocr!=null)ocr.close();super.onDestroy();}
 class MarkView extends View{
  Rect rect;String label="";final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
  MarkView(){super(GuideService.this);}
  void set(Rect r,String l){if(Objects.equals(rect,r)&&label.equals(l))return;rect=r==null?null:new Rect(r);label=l;invalidate();}
  @Override protected void onDraw(Canvas c){super.onDraw(c);if(rect==null)return;int[] xy=new int[2];getLocationOnScreen(xy);RectF r=new RectF(rect);r.offset(-xy[0],-xy[1]);r.inset(-dp(5),-dp(4));p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(3));p.setColor(0xff00d477);c.drawRoundRect(r,dp(8),dp(8),p);p.setStyle(Paint.Style.FILL);p.setTypeface(Typeface.DEFAULT_BOLD);p.setTextSize(dp(12));float w=p.measureText(label)+dp(18),x=Math.max(dp(2),Math.min(r.centerX()-w/2,getWidth()-w-dp(2)));float y=r.top-dp(30);boolean below=y<dp(8);if(below)y=r.bottom+dp(7);p.setColor(0xff086438);c.drawRoundRect(x,y,x+w,y+dp(23),dp(6),dp(6),p);Path a=new Path();float cx=Math.max(x+dp(7),Math.min(x+w-dp(7),r.centerX()));if(!below){a.moveTo(cx-dp(6),y+dp(22));a.lineTo(cx+dp(6),y+dp(22));a.lineTo(cx,r.top);}else{a.moveTo(cx-dp(6),y);a.lineTo(cx+dp(6),y);a.lineTo(cx,r.bottom);}a.close();c.drawPath(a,p);p.setColor(Color.WHITE);c.drawText(label,x+dp(9),y+dp(16),p);}
 }
}
