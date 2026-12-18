exec(open('visionman.py').read().replace("replace('0.5.7','0.5.9')","replace('0.5.7','0.6.1')").replace('"put(i+52,15)"','"put(i+52,17)"').rsplit("exec('buf=bytearray()'",1)[0])
# Add the foreground service type to the resource map while preserving existing string IDs.
resmap=end
assert unpack_from('<H',b,resmap)[0]==0x0180
_,_,resource_len=unpack_from('<HHI',b,resmap)
old_names=len(names)
names.extend(['foregroundServiceType','app.a17.assistant.ScreenVision','android.permission.FOREGROUND_SERVICE','android.permission.FOREGROUND_SERVICE_MEDIA_PROJECTION'])
fg_type=old_names
fg_name=old_names+1
items=(resource_len-8)//4
assert items<=fg_type
new_ids=bytes((fg_type-items)*4)+pack('<I',0x01010599)
b[resmap+resource_len:resmap+resource_len]=new_ids
put(resmap+4,resource_len+len(new_ids))
def first(kind,name):
 k=end+resource_len+len(new_ids)
 while k<len(b):
    t,h,l=unpack_from('<HHI',b,k)
    if t==kind and names[u(k+20)]==name:return k
    k+=l
 raise ValueError(name)
offset=first(259,'application')
b[offset:offset]=xmlnode('service',[(3,fg_name,0x03000008,fg_name),(5,no,0x12000008,0),(fg_type,no,0x11000008,0x20)])
offset=first(258,'queries')
permissions=(old_names+2,old_names+3)
b[offset:offset]=b''.join(xmlnode('uses-permission',[(3,p,0x03000008,p)]) for p in permissions)
exec('buf=bytearray()'+open('memman.py').read().split('buf=bytearray()')[1])
