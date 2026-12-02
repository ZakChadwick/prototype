# Figure 3 - analysis class diagram for Belfast Greenopoly (Graphviz)
# kind: "" normal, "abstract", "interface"
classes = {
 "Game": ("", ["roundNumber","endCondition"],
          ["takeTurn()","endTurn()","nextPlayer()","purchase(space)","declinePurchase()",
           "requestUpgrade(asset)","checkEligibility(player, asset)","confirmUpgrade(upgrade)",
           "acknowledgeCard()","isOver()","determineWinner()"]),
 "Player": ("", ["name","position","money","carbonImpactScore","sustainabilityScore","climateResilienceScore"],
            ["move(steps)","canAfford(amount)","pay(amount)","receive(amount)","hasUpgrade(type)",
             "adjustScores(carbon, sustainability, resilience)"]),
 "Dice": ("", [], ["roll()"]),
 "Board": ("", [], ["getSpace(position)"]),
 "BoardSpace": ("abstract", ["name","position"], ["land(player)"]),
 "OwnableSpace": ("abstract", ["price","baseFee"], ["calculateFee()","setOwner(player)"]),
 "PropertySpace": ("", ["developmentLevel"], []),
 "TransportSpace": ("", ["firmName"], []),
 "DistrictGroup": ("", ["colour"], []),
 "TransportNetwork": ("", ["level"], []),
 "Upgradeable": ("interface", None, ["availableUpgrades()","applyUpgrade(upgrade)"]),
 "SustainableUpgrade": ("", ["type","cost","feeIncrease","carbonEffect","sustainabilityEffect","resilienceEffect"], []),
 "CardSpace": ("", [], []),
 "SpecialSpace": ("", ["kind"], []),
 "Deck": ("", ["kind"], ["draw()","discard(card)","reshuffle()"]),
 "Card": ("", ["kind","title","explanation","moneyEffect","carbonEffect","sustainabilityEffect","resilienceEffect","reducedBy"],
          ["resolve(player)","reduceEffect()"]),
}
def rows(xs):
    return "<BR ALIGN='LEFT'/>".join(xs)+"<BR ALIGN='LEFT'/>" if xs else " "
def node(n,kind,a,o):
    if kind=="abstract":
        head=f'<B><I>{n}</I></B><BR/><FONT POINT-SIZE="10">{{abstract}}</FONT>'
    elif kind=="interface":
        head=f'<FONT POINT-SIZE="10">«interface»</FONT><BR/><B>{n}</B>'
    else:
        head=f"<B>{n}</B>"
    cells=[f'<TR><TD>{head}</TD></TR>']
    if a is not None: cells.append(f'<TR><TD ALIGN="LEFT" BALIGN="LEFT">{rows(a)}</TD></TR>')
    cells.append(f'<TR><TD ALIGN="LEFT" BALIGN="LEFT">{rows(o)}</TD></TR>')
    return f'{n} [label=<<TABLE BORDER="0" CELLBORDER="1" CELLSPACING="0" CELLPADDING="5" BGCOLOR="#f4f4f4">{"".join(cells)}</TABLE>>];'
E=[]
def comp(w,p,tw,tp,lab=""): E.append(f'{w} -> {p} [dir=back arrowtail=diamond taillabel="{tw}" headlabel="{tp}" label="{lab}"];')
def agg(w,p,tw,tp,lab=""): E.append(f'{w} -> {p} [dir=back arrowtail=odiamond taillabel="{tw}" headlabel="{tp}" label="{lab}"];')
def inh(sub,sup): E.append(f'{sup} -> {sub} [dir=back arrowtail=empty];')
def real(sub,sup): E.append(f'{sup} -> {sub} [dir=back arrowtail=empty style=dashed];')
def nav(a,b,ta,tb,lab): E.append(f'{a} -> {b} [arrowhead=vee taillabel="{ta}" headlabel="{tb}" label="{lab}"];')
def assoc(a,b,ta,tb,lab): E.append(f'{a} -> {b} [arrowhead=none taillabel="{ta}" headlabel="{tb}" label="{lab}"];')

comp("Game","Player","1","2..4","plays")
comp("Game","Board","1","1")
comp("Game","Dice","1","1")
comp("Game","Deck","1","2")
comp("Board","BoardSpace","1","1..*\\n{ordered}")
inh("OwnableSpace","BoardSpace"); inh("CardSpace","BoardSpace"); inh("SpecialSpace","BoardSpace")
E.append('OwnableSpace:s -> PropertySpace [dir=back arrowtail=empty];'); E.append('OwnableSpace:s -> TransportSpace [dir=back arrowtail=empty];')
E.append('ownMid [shape=point width=0.01 label="" xlabel="owner" fontname="Helvetica" fontsize=11];'); E.append('OwnableSpace:w -> ownMid [arrowhead=none taillabel="0..*" labelangle=-40 labeldistance=2.6];'); E.append('ownMid -> Player [arrowhead=none headlabel="0..1" labelangle=40 labeldistance=2.2];')
nav("PropertySpace","DistrictGroup","1..*","1","belongs to")
nav("TransportSpace","TransportNetwork","4","1","part of")
real("PropertySpace","Upgradeable"); real("TransportNetwork","Upgradeable")
nav("PropertySpace","SustainableUpgrade","0..*","0..*","installed")
nav("TransportNetwork","SustainableUpgrade","0..1","0..3","installed")
agg("Deck","Card","1","0..*")
nav("CardSpace","Deck","0..*","1","draws from")
out=['digraph G {','rankdir=TB; nodesep=0.5; ranksep=0.7; splines=polyline; newrank=true;',
 'node [shape=plain fontname="Helvetica" fontsize=12];',
 'edge [fontname="Helvetica" fontsize=11 labeldistance=1.8 labelangle=35 color="#333333"];']
out+= [node(n,*v) for n,v in classes.items()]
out.append('PlayerNote [shape=note fontname="Helvetica" fontsize=11 style=filled fillcolor="#ffffff" label="All three indicators: higher is better.\\nMoney may go negative; debt counts\\nagainst the final score."];')
out.append('Player -> PlayerNote [style=dashed arrowhead=none];')
out+=E+['}']
open('class.dot','w').write("\n".join(out))
