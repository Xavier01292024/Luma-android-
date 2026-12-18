exec(open('calmman.py').read().replace("replace('0.5.7','0.5.8')","replace('0.5.7','0.5.9')").replace("put(i+52,14)","put(i+52,15)").split("exec('buf=bytearray()'")[0])
def xmlnode(tag, attrs):
    tag_id=names.index(tag)
    return (pack('<HHIIIII',258,16,36+20*len(attrs),1,no,no,tag_id)
            +pack('<6H',20,20,len(attrs),0,0,0)
            +b''.join(pack('<5I',44,key,raw,kind,val) for key,raw,kind,val in attrs)
            +pack('<HHIIIII',259,16,24,1,no,no,tag_id))
names.extend(['app.a17.assistant.Vision','android.permission.CAMERA'])
vision=names.index('app.a17.assistant.Vision')
b[i:i]=xmlnode('activity',[(3,vision,0x03000008,vision),(5,no,0x12000008,0)])
j=end
while j<len(b):
    typ,h,l=unpack_from('<HHI',b,j)
    if typ==258 and names[u(j+20)]=='queries':break
    j+=l
assert j<len(b)
camera=names.index('android.permission.CAMERA')
b[j:j]=xmlnode('uses-permission',[(3,camera,0x03000008,camera)])
exec('buf=bytearray()'+open('memman.py').read().split('buf=bytearray()')[1])
