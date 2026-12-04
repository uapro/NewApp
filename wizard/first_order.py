from pathlib import Path
import json,copy
p=Path("app/src/main/assets/scenarios.json")
base=json.loads(p.read_text())
def m(h,*a,private=False):
    return dict(hint=h,anchors=list(a),manual=True,advance=False,context=[],private=private)
def s(h,*a,ctx=()):
    return dict(hint=h,anchors=list(a),manual=False,advance=True,context=list(ctx),private=False)
def phase(name,steps):
    return [dict(copy.deepcopy(x),phase=name) for x in steps]
reg=base[3]["steps"]; lang=base[0]["steps"]; card=base[4]["steps"]
search=[
m("Вернитесь на главную страницу Pinduoduo. Откройте поиск. Введите название желаемого товара на английском или китайском. Можно использовать фото через значок камеры. Выполните поиск и нажмите «Готово».","Search","搜索"),
m("При необходимости примените фильтры: Sales — продажи, Price — цена, Brand — бренд, Filter — условия поиска. Диапазон цен в фильтре указан в CNY. Нажмите Confirm для применения или пропустите фильтры.","Filter","筛选"),
m("Выберите подходящий товар. Сравните цену, количество продаж и отметки продавца. Откройте карточку. Для прямой доставки ищите KZ / Free Shipping."),
m("Проверьте Total Sold, отзывы, повторных покупателей, срок отправки и данные продавца. Отметки Flagship и Authorized не гарантируют качество товара.","Total Sold","Positive Reviews","Flagship"),
m("Прокрутите карточку до Item Reviews — отзывы. Откройте See all. Посмотрите Picture, Video, Latest и замечания покупателей. Если товар не подходит, вернитесь к поиску.","Item Reviews","商品评价"),
m("Вернитесь в карточку выбранного товара. Уточните цену, характеристики, наличие доставки и вес/объём для карго. Сравните общую стоимость. Нажмите «Готово», если товар подходит.")]
buy=[
m("Нажмите красную кнопку с ценой справа внизу, чтобы открыть выбор характеристик. Если есть несколько вариантов покупки, сверяйте условия и не оплачивайте пока.","Buy Now","立即购买","立即抢购"),
m("Выберите нужную комплектацию, цвет, размер и количество. Проверьте цену выбранного варианта, а не минимальную цену из ленты."),
s("Нажмите Buy Now для перехода к оформлению заказа, если это кнопка перехода, а не оплаты. Не подтверждайте списание денег.","Buy Now","立即购买")]
checkout_direct=[
m("На экране оформления выберите сохранённый адрес в Казахстане. Убедитесь, что выбран именно ваш адрес и товар поддерживает прямую доставку.","Address","收货地址",private=True),
s("Откройте строку выбора пункта выдачи.","Pickup point","Pick-up point","自提点","选择自提点"),
m("Выберите удобный пункт выдачи по адресу и графику. Нажмите 确认自提点 / Confirm и проверьте, что пункт сохранился.","确认自提点","Confirm pickup point"),
m("Проверьте способ получения, стоимость и срок доставки. Если требуется ИИН, введите его самостоятельно в Pinduoduo; не передавайте помощнику.",private=True)]
checkout_cargo=[
m("На оформлении выберите сохранённый китайский адрес вашего карго. Сверьте ID, телефон и склад с приложением карго.",private=True),
m("Если Pinduoduo предлагает выбор филиала карго, выберите свой пункт выдачи. Если используется отдельное приложение карго, проверьте пункт в нём. Сверьте стоимость и условия доставки.",private=True)]
pay=[
m("Проверьте выбранный товар, количество, адрес, способ доставки и Total. Для прямой доставки проверьте VAT; не прибавляйте его повторно, если он уже включён. Для карго учитывайте отдельную стоимость перевозки.",private=True),
m("Выберите Credit/Debit Card. Проверьте сохранённую карту и итоговую сумму. Нажмите Pay now самостоятельно только если согласны с заказом и суммой. Не нажимайте повторно при неопределённом результате.",private=True),
m("Если требуется подтверждение банка, SMS, CVV или пароль, вводите их самостоятельно в Pinduoduo или приложении банка. При ошибке проверьте статус заказа и списание до новой попытки.",private=True),
m("Убедитесь, что Pinduoduo показал Payment Successful — оплата успешна. Если такого подтверждения нет, проверьте My orders и банк. Не отмечайте шаг выполненным, пока статус неизвестен.","Payment Successful","支付成功",private=True),
s("Нажмите View order details — детали заказа.","View order details","查看订单详情"),
m("В деталях проверьте Packing order / статус подготовки, товар, адрес и Paid — фактическую сумму. Нажмите «Готово» только если заказ действительно оформлен.","Packing order","Paid","待发货","实付款",private=True),
m("Первый заказ оформлен. Для дальнейшего отслеживания откройте You → My orders → All. Раздел отслеживания в исходной инструкции основан преимущественно на карго-доставке.","My orders","我的订单")]
def checkpoint(title):
    return m(title+" Если этап уже выполнен, проверьте результат и воспользуйтесь кнопкой «К этапу» в приложении.")
def route(cargo):
    delivery=base[1]["steps"] if cargo else base[2]["steps"][:5]
    return phase("Регистрация", [checkpoint("Начните регистрацию. Если аккаунт уже есть, не создавайте новый.")]+reg)+phase("Язык и валюта",[checkpoint("Проверьте настройки языка и валюты.")]+lang)+phase("Банковская карта",[checkpoint("Проверьте, привязана ли нужная карта.")]+card)+phase("Поиск и выбор товара",search)+phase("Адрес доставки",[m("Сохраните выбранный товар в избранное или запомните его, затем перейдите к настройке адреса. После сохранения вернитесь в карточку.")]+delivery)+phase("Оформление",[m("Вернитесь к выбранному товару. Сверьте, что это именно выбранный товар.")]+buy)+phase("Доставка",checkout_cargo if cargo else checkout_direct)+phase("Оплата и проверка заказа",pay)
routes=[{"name":"Первый заказ — доставка в Казахстан","steps":route(False)},{"name":"Первый заказ — через карго","steps":route(True)}]
p.write_text(json.dumps(routes+base,ensure_ascii=False,indent=2))
p=Path("app/build.gradle")
t=p.read_text()
import re
t=re.sub(r"versionCode\s+\d+","versionCode 4",t)
t=re.sub(r"versionName\s+['\"][^'\"]+['\"]","versionName '1.3'",t)
p.write_text(t)
p=Path("app/src/main/java/kz/pdd/assistant/MainActivity.java")
t=p.read_text().replace("Pinduoduo Помощник 1.2","Pinduoduo Помощник 1.3")
a=t.index('desc.setText(');b=t.index(');desc.setTextSize',a)
t=t[:a]+'''desc.setText("Первый заказ от начала до конца. Выберите прямую доставку или карго. Мастер проведёт по этапам регистрации, настроек, выбора товара, доставки и оплаты. Нажатия и платежи выполняете только вы. Можно продолжить сохранённый шаг или выбрать уже необходимый этап. Анализ локальный; облачный ИИ не подключён.")'''+t[b+1:]
t=t.replace('s.setSelection(0)','s.setSelection(Math.min(p.getInt("scenario",0),d.names().length-1))')
# Insert resume and phase navigation after stop button, no indices changed.
pos=t.index('l.addView(stop,6);')+len('l.addView(stop,6);')
t=t[:pos]+'''
  Button resume=new Button(this);resume.setText("Продолжить сохранённый шаг");resume.setOnClickListener(v->{if(!VersionGate.compatible(this)){Toast.makeText(this,VersionGate.message(this),Toast.LENGTH_LONG).show();return;}p.edit().putBoolean("enabled",true).putLong("session",System.currentTimeMillis()).apply();Intent i=getPackageManager().getLaunchIntentForPackage(VersionGate.PACKAGE);if(i!=null)startActivity(i);});l.addView(resume,7);
  Button phase=new Button(this);phase.setText("К этапу (если предыдущие выполнены)");phase.setOnClickListener(v->{int sc=s.getSelectedItemPosition();org.json.JSONArray steps=d.steps(sc);java.util.ArrayList<String> names=new java.util.ArrayList<>();java.util.ArrayList<Integer> indexes=new java.util.ArrayList<>();String previous="";for(int k=0;k<steps.length();k++){String n=steps.optJSONObject(k).optString("phase","Сценарий");if(!n.equals(previous)){names.add(n);indexes.add(k);previous=n;}}new android.app.AlertDialog.Builder(this).setTitle("Выберите этап").setItems(names.toArray(new String[0]),(dialog,which)->{if(!VersionGate.compatible(this)){Toast.makeText(this,VersionGate.message(this),Toast.LENGTH_LONG).show();return;}p.edit().putInt("scenario",sc).putInt("step",indexes.get(which)).putBoolean("enabled",true).putBoolean("auto",auto.isChecked()).putLong("session",System.currentTimeMillis()).apply();Intent i=getPackageManager().getLaunchIntentForPackage(VersionGate.PACKAGE);if(i!=null)startActivity(i);}).show();});l.addView(phase,8);
'''+t[pos:]
p.write_text(t)
p=Path("app/src/main/java/kz/pdd/assistant/GuideService.java")
t=p.read_text()
t=t.replace('title.setText(data.scenario(scenario()).optString("name")+"  •  "+(step()+1)+" / "+steps().length());','title.setText(current().optString("phase",data.scenario(scenario()).optString("name"))+"  •  "+(step()+1)+" / "+steps().length());')
# Manual step completion cannot be mistaken for verification by the app.
t=t.replace('Сценарий завершён. Проверьте результат в Pinduoduo.','Сценарий завершён по вашим подтверждениям. Проверьте результат в Pinduoduo.')
# avoid capturing financial and identity data in screen states outside designated manual steps
p.write_text(t)
print("FIRST ORDER ROUTES:",[(x["name"],len(x["steps"])) for x in routes])
