"""Emit the offline preview. Motion and Surface use one small, numeric subset
of Java. Keep the formulas in java/ and run this file to regenerate Luma.html."""
from pathlib import Path
import re
root=Path(__file__).resolve().parents[1]
web=root/'web'
# Remove a class definition but preserve the body in a function closure.
def translate(name):
    s=(root/'java'/(name+'.java')).read_text().split('class '+name)[1].split('{',1)[1].rsplit('}',1)[0]
    def method(m):
        args=','.join(p.split()[-1] for p in m[2].split(',') if p)
        return '    function '+m[1]+'('+args+'){'
    s=re.sub(r'^    (?:boolean|void|float|int) (\w+)\(([^)]*)\)\{',method,s,flags=re.M)
    s=re.sub(r'new (float|int)\[(.*?)\]',lambda m:'new '+('Float32' if m[1]=='float' else 'Int32')+'Array('+m[2]+')',s)
    s=s.replace('384*384','600*600')
    s=re.sub(r'\b(?:final )?(?:int|float|boolean)(?:\[\])? ', 'let ',s)
    s=s.replace('(float)','')
    s=re.sub(r'(?<=\d)f\b','',s)
    while '(int)' in s:
        start=s.index('(int)')
        pos=start+5
        while s[pos].isalnum():pos+=1
        if s[pos]=='(':
            level=1
            pos+=1
            while level:
                level+=(s[pos]=='(')-(s[pos]==')')
                pos+=1
        s=s[:start]+'Math.trunc('+s[start+5:pos]+')'+s[pos:]
    return s
js='''function createToy(){
    const {abs,min,max,sin,cos,atan2,sqrt,exp}=Math;
'''+translate('Motion')+translate('Surface')+'''
    studio(); resetWater();
    return {advance,start,steer,lift,wet,metal,orb,grab,pixels,tailX,tailY,pathX,pathY,ribbon,strands,x,y,u,v,resetWater,
    '''+',\n    '.join('get '+k+'(){return '+k+'}, set '+k+'(value){'+k+'=value}' for k in
        'trails energy phase turn flare nx ny hitAngle rim bx by bu bv stirring clock impact'.split())+'''};
}
'''
head=(web/'head.html').read_text()
text=head+(web/'art.js').read_text()+js+(web/'play.js').read_text()+'\n</script></html>\n'
(root/'Luma.html').write_text(text)
