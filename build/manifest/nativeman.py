exec(open('coachman.py').read().replace("replace('0.5.7','0.6.1')","replace('0.5.7','0.6.47')").replace('"put(i+52,17)"','"put(i+52,63)"').rsplit("exec('buf=bytearray()'",1)[0])
for name in ['app.a17.assistant.EmulatorPanel','app.a17.assistant.DeviceTools','app.a17.assistant.LumaBrowser','app.a17.assistant.SpecialModes','app.a17.assistant.LumaHelp','app.a17.assistant.CodeConsole','app.a17.assistant.JavaCompilePage','app.a17.assistant.VoicePage','app.a17.assistant.IssueResearch','app.a17.assistant.WakeEntry','app.a17.assistant.OtgPage','app.a17.assistant.TermuxPage','app.a17.assistant.WakeListener','android.permission.FOREGROUND_SERVICE_MICROPHONE','android.intent.action.MAIN','android.intent.category.LAUNCHER','category','android.permission.RECEIVE_BOOT_COMPLETED','android.intent.action.BOOT_COMPLETED']:
    if name not in names:
        names.append(name)
def attribute(name):
    return [(3,names.index(name),0x03000008,names.index(name))]
for name in ('property','value','app.a17.assistant.FloatKeeper','android.permission.FOREGROUND_SERVICE_SPECIAL_USE','android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE','User-visible Luma floater and local chat handoff'):
    if name not in names:
        names.append(name)
value_idx=names.index('value')
map_len=resource_len+len(new_ids)
map_items=(map_len-8)//4
if value_idx>=map_items:
    extension=bytes((value_idx-map_items)*4)+pack('<I',0x01010024)
    b[resmap+map_len:resmap+map_len]=extension
    put(resmap+4,map_len+len(extension))
    resource_len+=len(extension)
offset=first(259,'application')
subtype=names.index('User-visible Luma floater and local chat handoff')
property_node=xmlnode('property',attribute('android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE')+[(value_idx,subtype,0x03000008,subtype)])
service=xmlnode('service',attribute('app.a17.assistant.FloatKeeper')+[(5,no,0x12000008,0),(fg_type,no,0x11000008,0x40000000)])
b[offset:offset]=service[:-24]+property_node+service[-24:]
offset=first(258,'queries')
b[offset:offset]=xmlnode('uses-permission',attribute('android.permission.FOREGROUND_SERVICE_SPECIAL_USE'))
offset=first(259,'application')
b[offset:offset]=xmlnode('activity',attribute('app.a17.assistant.EmulatorPanel')+[(5,no,0x12000008,0)])
offset=first(259,'application')
b[offset:offset]=xmlnode('activity',attribute('app.a17.assistant.DeviceTools')+[(5,no,0x12000008,0)])
offset=first(259,'application')
b[offset:offset]=xmlnode('activity',attribute('app.a17.assistant.LumaBrowser')+[(5,no,0x12000008,0)])
offset=first(259,'application')
b[offset:offset]=xmlnode('activity',attribute('app.a17.assistant.SpecialModes')+[(5,no,0x12000008,0)])
offset=first(259,'application')
b[offset:offset]=xmlnode('activity',attribute('app.a17.assistant.LumaHelp')+[(5,no,0x12000008,0)])
offset=first(259,'application')
b[offset:offset]=xmlnode('activity',attribute('app.a17.assistant.CodeConsole')+[(5,no,0x12000008,0)])
offset=first(259,'application')
b[offset:offset]=xmlnode('activity',attribute('app.a17.assistant.JavaCompilePage')+[(5,no,0x12000008,0)])
offset=first(259,'application')
b[offset:offset]=xmlnode('activity',attribute('app.a17.assistant.VoicePage')+[(5,no,0x12000008,0)])
offset=first(259,'application')
b[offset:offset]=xmlnode('activity',attribute('app.a17.assistant.IssueResearch')+[(5,no,0x12000008,0)])
for activity in ('app.a17.assistant.WakeEntry','app.a17.assistant.OtgPage','app.a17.assistant.TermuxPage'):
    offset=first(259,'application')
    b[offset:offset]=xmlnode('activity',attribute(activity)+[(5,no,0x12000008,0)])
offset=first(259,'application')
b[offset:offset]=xmlnode('service',attribute('app.a17.assistant.WakeListener')+[(5,no,0x12000008,0),(fg_type,no,0x11000008,0x80)])
offset=first(258,'queries')
b[offset:offset]=xmlnode('uses-permission',attribute('android.permission.FOREGROUND_SERVICE_MICROPHONE'))

for name in ('app.a17.assistant.HtmlOpen','android.intent.action.SEND','android.intent.category.DEFAULT','text/html','application/xhtml+xml'):
    if name not in names:
        names.append(name)
def html_filter(action):
    node=xmlnode('intent-filter',[])
    content=xmlnode('action',attribute(action))+xmlnode('category',attribute('android.intent.category.DEFAULT'))
    for mime in ('text/html','application/xhtml+xml'):
        idx=names.index(mime)
        content+=xmlnode('data',[(names.index('mimeType'),idx,0x03000008,idx)])
    return node[:36]+content+node[36:]
offset=first(259,'application')
entry=xmlnode('activity',attribute('app.a17.assistant.HtmlOpen')+[(5,no,0x12000008,1)])
b[offset:offset]=entry[:-24]+html_filter('android.intent.action.VIEW')+html_filter('android.intent.action.SEND')+entry[-24:]
offset=first(258,'queries')
if 'com.termux.permission.RUN_COMMAND' not in names:
    names.append('com.termux.permission.RUN_COMMAND')
b[offset:offset]=xmlnode('uses-permission',attribute('com.termux.permission.RUN_COMMAND'))
offset=first(258,'queries')
b[offset:offset]=xmlnode('uses-permission',attribute('android.permission.RECEIVE_BOOT_COMPLETED'))
offset=first(259,'receiver')
boot_filter=xmlnode('intent-filter',[])
b[offset:offset]=boot_filter[:36]+xmlnode('action',attribute('android.intent.action.BOOT_COMPLETED'))+boot_filter[36:]
offset=first(259,'queries')
intent=xmlnode('intent',[])
query=intent[:36]+xmlnode('action',attribute('android.intent.action.MAIN'))+xmlnode('category',attribute('android.intent.category.LAUNCHER'))+intent[36:]
b[offset:offset]=query
for name in ('package','com.termux'):
    if name not in names:
        names.append(name)
offset=first(259,'queries')
b[offset:offset]=xmlnode('package',attribute('com.termux'))
for name in ('meta-data','resource','app.a17.assistant.ScreenControls',
             'android.permission.BIND_ACCESSIBILITY_SERVICE','android.accessibilityservice.AccessibilityService',
             'android.accessibilityservice','Luma app controls'):
    if name not in names:
        names.append(name)
resource_idx=names.index('resource')
map_len=u(resmap+4)
extension=bytes((resource_idx-(map_len-8)//4)*4)+pack('<I',0x01010025)
b[resmap+map_len:resmap+map_len]=extension
put(resmap+4,map_len+len(extension))
resource_len+=len(extension)
permission=names.index('android.permission.BIND_ACCESSIBILITY_SERVICE')
label=names.index('Luma app controls')
service=xmlnode('service',[(1,label,0x03000008,label)]+attribute('app.a17.assistant.ScreenControls')+
                [(4,permission,0x03000008,permission),(5,no,0x12000008,1)])
service_filter=xmlnode('intent-filter',[])
service_filter=service_filter[:36]+xmlnode('action',attribute('android.accessibilityservice.AccessibilityService'))+service_filter[36:]
metadata=xmlnode('meta-data',attribute('android.accessibilityservice')+[(resource_idx,no,0x01000008,0x7f020001)])
offset=first(259,'application')
b[offset:offset]=service[:-24]+service_filter+metadata+service[-24:]
import os
if os.environ.get('LUMA_PORTABLE')=='1':
    names[names.index('app.luma.buddy.zen')]='app.luma.buddy.fresh'
    names[names.index('Luma')]='Luma Offline'
exec('buf=bytearray()'+open('memman.py').read().split('buf=bytearray()')[1])
