exec(open('memman.py').read().replace('0.5.7','0.5.8').replace('put(i+52,13)','put(i+52,14)').split('buf=bytearray()')[0])
i=end
while i<len(b):
 t,h,l=unpack_from('<HHI',b,i)
 if t==259 and names[u(i+20)]=='application':break
 i+=l
assert i<len(b)
r=len(names);names.extend(['receiver','app.a17.assistant.Reminder'])
no=0xffffffff
head=lambda typ,size:pack('<HHIIIII',typ,16,size,1,no,no,r)
node=head(258,76)+pack('<6H',20,20,2,0,0,0)+pack('<5I',44,3,r+1,0x03000008,r+1)+pack('<5I',44,5,no,0x12000008,0)+head(259,24)
b[i:i]=node
exec('buf=bytearray()'+open('memman.py').read().split('buf=bytearray()')[1])
