from pathlib import Path
import json
p=Path("app/src/main/assets/scenarios.json")
old=json.loads(p.read_text())
def step(h, a=(), manual=False, auto=False, context=(), private=False):
    return dict(hint=h, anchors=list(a), manual=manual, advance=auto, context=list(context), private=private)
def s(h,a=(),ctx=()):
    return step(h,a,auto=True,context=ctx)
def m(h,a=(),ctx=(),private=False):
    return step(h,a,manual=True,context=ctx,private=private)
profile=s("Нажмите «You / 个人中心» — личный кабинет, справа внизу.",["You","个人中心"])
address=s("Нажмите «Address / 收货地址» — адреса доставки.",["Address","收货地址"])
lang=[
profile,
s("Нажмите шестерёнку «Settings / 设置» вверху справа.",["Settings","设置"]),
s("Нажмите строку со значком глобуса — настройки страны, языка и валюты.",["国家与地区/语言","国家与地区","Country/Region/Language","Country/Region & Language","Country/Region"]),
s("Откройте строку Language / 语言.",["Language","语言"],["Currency","币种"]),
s("Выберите English — английский язык.",["English"]),
s("Откройте Currency / 币种 — валюта.",["Currency","币种"]),
s("Выберите KZT — тенге.",["KZT","Kazakhstani Tenge","KZT (₸)"]),
s("Нажмите Confirm / 确定, чтобы сохранить настройки.",["Confirm","确定","确认"],["Language","语言","Currency","币种"]),
m("Проверьте, что интерфейс стал английским. В карточках товара цены могут быть в KZT, в ленте — в CNY. Нажмите «Готово».")]
cargo=[
m("Откройте своё приложение карго, раздел «Склад». Подготовьте личный ID, китайский телефон и адрес. Вернитесь в Pinduoduo и нажмите «Готово»."),
profile,address,
s("Нажмите Add delivery address in China — добавить адрес в Китае.",["Add delivery address in China","新增收货地址","添加收货地址","添加中国收货地址"]),
m("Поле 收货人 — получатель. Для Jańa Post вставьте СВОЙ ID из раздела «Склад» целиком. Для другого карго — данные по его инструкции. После ввода нажмите «Готово».",["收货人","Recipient","Receiver","Consignee","请输入收货人"],private=True),
m("Поле 手机号 — телефон. Введите китайский номер склада из своего приложения карго, не казахстанский номер. Нажмите «Готово».",["手机号","手机号码","Phone number","Mobile number","联系电话","请输入手机号"],private=True),
m("Поле 地区 — регион. Откройте строку и выберите провинцию, город, район ИМЕННО своего склада. Не используйте регион из примера без сверки. После выбора нажмите «Готово».",["地区","所在地区","Region","Area","请选择地区"],private=True),
m("Поле 详细地址 — подробный адрес. Вставьте оставшуюся часть китайского адреса склада. Сохраните личный ID в адресе, если это требует карго. Нажмите «Готово».",["详细地址","Detailed address","Street address","Address details","请输入详细地址"],private=True),
m("Сверьте получателя, телефон, регион и подробный адрес с приложением карго. Нажмите 保存 / Save в Pinduoduo, затем «Готово» только после сохранения.",["保存","Save","保存地址"],private=True),
m("Проверьте, что новый китайский адрес есть в списке. При желании сделайте его основным. ПВЗ карго выбирается при оформлении заказа.",["Default","默认","Автовыбор","Auto-select"],private=True)]
direct=[profile,address,
s("Нажмите добавление адреса в Казахстане. Не выбирайте китайский адрес.",["Add address in Kazakhstan","Add delivery address in Kazakhstan","Add address","添加地址","新增地址"]),
m("Заполните форму собственными данными получателя и адресом в Казахстане. Нажмите «Готово», когда все поля заполнены.",private=True),
m("Сохраните адрес. Убедитесь, что он появился в списке.",["Save","保存","保存地址"],private=True),
m("Откройте выбранный товар с прямой доставкой и перейдите на экран оформления. Не оплачивайте заказ на этом шаге."),
s("Нажмите строку выбора пункта выдачи.",["Pickup point","Pick-up point","自提点","选择自提点"]),
m("Выберите удобный ПВЗ по адресу и времени работы. Нажмите 确认自提点 / Confirm, затем «Готово».",["确认自提点","Confirm pickup point","Confirm"]),
m("На оформлении проверьте способ доставки, ПВЗ, стоимость и срок. ИИН вводите самостоятельно только в Pinduoduo, если он требуется. Сверьте VAT и Total. Не подтверждайте оплату, пока не проверите сумму.",private=True)]
registration=[
m("Прочитайте политику конфиденциальности. Если согласны, продолжите в Pinduoduo.",["Agree","同意","同意并继续","Accept"]),
m("Выберите Continue with phone number — вход по номеру телефона.",["Continue with phone number","手机号登录","手机号码登录"]),
m("Выберите Kazakhstan (+7). Введите собственный номер без повторного +7. Нажмите Continue самостоятельно.",["Kazakhstan","+7"],private=True),
m("Введите код SMS или WhatsApp непосредственно в Pinduoduo. Не сообщайте его помощнику.",private=True),
m("Проверьте, что открылась главная страница. Нажмите «Готово».")]
cards=[profile,s("Откройте Wallet — кошелёк.",["Wallet","钱包","多多钱包"]),
s("Откройте Bank Cards — банковские карты.",["Bank Cards","银行卡"]),
m("Выберите добавление карты. Введите номер карты, имя латиницей как на карте, срок и CVV непосредственно в Pinduoduo. Не передавайте данные помощнику.",private=True),
m("Нажмите 下一步 — далее. При запросе создайте и повторите шестизначный пароль в Pinduoduo.",private=True),
m("Проверьте, что карта появилась в кошельке. При отказе проверьте условия банка. Нажмите «Готово».",private=True)]
items=[{"name":"Настройка: язык и валюта","steps":lang},{"name":"Настройка: адрес склада карго","steps":cargo},{"name":"Настройка: прямая доставка в Казахстан","steps":direct},{"name":"Регистрация аккаунта","steps":registration},{"name":"Привязка банковской карты","steps":cards}]
for i in [6,7,8,9,10]:
    row=old[i]
    for st in row["steps"]:
        st["advance"]=False
        st["private"]=bool(st.get("manual"))
    items.append(row)
p.write_text(json.dumps(items,ensure_ascii=False,indent=2))
p=Path("app/build.gradle")
p.write_text(p.read_text().replace("versionCode 2; versionName '1.1'","versionCode 3; versionName '1.2'").replace("    implementation 'com.google.mlkit:translate:17.0.3'\n",""))
p=Path("app/src/main/java/kz/pdd/assistant/MainActivity.java")
t=p.read_text().replace("Pinduoduo Помощник 1.1","Pinduoduo Помощник 1.2")
a=t.index('desc.setText(');b=t.index(');desc.setTextSize',a)
t=t[:a]+'''desc.setText("Пошаговый мастер настройки Pinduoduo 8.34.0. Выберите цель, затем следуйте выделенной кнопке и подсказке. После распознанного перехода мастер может перейти к следующему шагу. Для ввода данных нажимайте «Готово» только после выполнения. Личный ID и адрес берите из своего приложения карго. Коды, банковские данные и пароли вводите самостоятельно. Нажатия выполняете только вы. Анализ локальный, без облачного ИИ.")'''+t[b+1:]
t=t.replace('Math.min(p.getInt("scenario",0),d.names().length-1)','0').replace('Автоматически обновлять перевод (после включения)','Автоматически распознавать следующий экран').replace('p.getBoolean("auto",true)','true').replace('2. Запустить помощник и Pinduoduo','2. Начать пошаговую настройку')
p.write_text(t)
p=Path("app/src/main/res/xml/guide_service.xml")
p.write_text(p.read_text().replace("typeViewScrolled|typeWindowsChanged","typeViewScrolled|typeWindowsChanged|typeViewClicked"))
p=Path("app/src/main/res/values/strings.xml")
p.write_text(p.read_text().replace("Перевод и подсказки","Пошаговые подсказки"))
