from struct import pack,unpack_from,pack_into
b=bytearray(open('releases/0.5.2/alerts.axml','rb').read())
u=lambda off:unpack_from('<I',b,off)[0]
def put(off,val):pack_into('<I',b,off,val)
n=u(16);base=8+u(28);end=8+u(12)
def txt(j):
 p=base+u(36+j*4);return b[p+2:p+2+unpack_from('<H',b,p)[0]*2].decode('utf-16le')
names=list(map(txt,range(n)))
assert names[17]=='0.5.2'
names[17]='0.5.7'
i=end
while i<len(b):
 t,h,l=unpack_from('<HHI',b,i)
 if t in (258,259):
  tag=names[u(i+20)]
  if t==258:
   if tag=='manifest':assert u(i+52)==8;put(i+52,13)
   if tag=='intent':start=b[i:i+l]
   if tag=='data':data=b[i:i+l+24]
   if tag=='action':action=b[i:i+l+24]
  elif tag=='queries':pos=i
  elif tag=='intent':finish=b[i:i+l]
 i+=l
def elem(unit,value):
 clone=bytearray(unit)
 if value not in names:names.append(value)
 for off in (44,52):pack_into('<I',clone,off,names.index(value))
 return clone
insert=bytearray()
for mime in ('text/*','application/zip','application/javascript','application/json','application/xml'):
 insert+=start+elem(action,'android.intent.action.VIEW')+elem(data,mime)+finish
b[pos:pos]=insert
buf=bytearray();idx=bytearray()
for name in names:
 idx+=pack('<I',len(buf));buf+=pack('<H',len(name))+name.encode('utf-16le')+bytes(2)
buf+=bytes(-len(buf)%4)
b[36:end]=idx+buf
put(12,28+len(idx)+len(buf));put(16,len(names));put(28,28+len(idx));put(4,len(b))
open('auto.axml','wb').write(b)
