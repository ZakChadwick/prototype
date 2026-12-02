# Belfast Greenopoly report: every change made

---

## Cover page

```diff
- Date: 09-12-2026
+ Date: 04-12-2026
```

```diff
- Davidson, Jodi, 404731166
+ Davidson, Jodi, 40473166
```

---

## 1.2 Requirements Elicitation Process

```diff
  No direct pupil consultation or usability testing is evidenced at this stage.
+ Once a playable prototype exists, the team plans a short usability test in which a small group of pupils completes the four main use cases, followed by a brief questionnaire.
```

---

## 1.4.1 Belfast-based Development Spaces

```diff
  ...increasing the space's in-game development level and the fee other players pay when they land there.
+ During their own turn, a player may buy any number of upgrades they can afford, choosing from those available for each asset.
```

---

## 1.4.3 Climate Event and Community Action Cards

```diff
  ...The financial or scoring effect is a game rule and must not be presented as a measured real-world cost or benefit.
+ A card's effect is reduced if the player owns a matching upgrade, for example sustainable drainage reducing flood repair costs.
```

---

## 1.4.4 Environmental Scoring and Financial Management

```diff
  Game points are illustrative rather than measured reductions in emissions.
+ All three indicators are scored so that higher is better. Fees and card costs are always paid, so money may go negative; any debt counts against the final score.
- Scoring weights, costs and tie-break rules remain to be agreed.
+ Environmental performance will carry more weight than money in the final score, so players cannot win through income alone. Exact scoring weights, costs and tie-break rules remain to be agreed.
```

---

## 1.4.5 Other Board Spaces and Rules

```diff
  Their precise effects remain to be agreed.
+ In the class model (Figure 3) each is a SpecialSpace identified by its kind; once agreed, its land() behaviour will make the player pay, receive money or adjust indicators.
```

---

## 1.6 Sustainability Considerations

```diff
- The game supports climate education through financial and environmental trade-offs, particularly SDG 13 targets 13.1 and 13.3 [6].
+ The game supports climate education through financial and environmental trade-offs, particularly SDG 13 targets 13.1, 13.2 and 13.3 [6].
```

New paragraph added at the end of 1.6:

```diff
+ Target 13.1 (resilience to climate hazards) is reflected in flood and heatwave event cards, sustainable drainage and flood-resilient upgrades, and the climate-resilience score. Target 13.2 (integrating climate measures into policy) is reflected in policy-based spaces such as the Carbon Levy and Climate Accountability Centre, drawing on Belfast's net-zero framework [1]. Target 13.3 (climate education and awareness) is the game's primary aim: each card explains the real-world issue it represents, and the transport upgrades show the emission benefits of shared, electric and public transport.
```

---

## 2.2.1 Take Turn

*Added so the text matches Figure 4.*

```diff
- 5. The system invokes the appropriate space behaviour, such as purchase, fee or special card.
+ 5. The system invokes the appropriate space behaviour: a purchase offer, a fee paid to the owner, a card or a special-space effect.
- 6. System updates resources and scores.
+ 6. System updates resources and scores; the player may then make any number of upgrades (see 2.2.3).
```

```diff
- Alternative flows: if a rule prevents movement or requires an additional action, the system follows that rule.
+ Alternative flows: if the end condition is met, the system determines the winner and shows the financial and environmental results instead of passing control.
- Postcondition: the turn is recorded and the next player is active.
+ Postcondition: the turn is complete and the next player is active, or the game has ended and the results are shown.
```

---

## 2.2.3 Upgrade Sustainable Infrastructure

```diff
- Preconditions: the player owns the relevant property or complete transport set.
+ Preconditions: the player owns the relevant property or complete transport set, and it is their own turn (any number of upgrades may be made per turn).
```

*Added so the text matches Figure 6:*

```diff
- 2. System displays the available upgrade and cost.
+ 2. System displays the available upgrades with their costs and effects.
- 3. Player confirms.
+ 3. Player chooses one upgrade.
```

---

## 2.2.4 Draw and Resolve Card

```diff
- Objective: apply a climate event or community action.
+ Objective: apply a Climate Event or Community Action card.
```

```diff
- 3. System applies the stated resource or score change.
+ 3. System applies the stated resource or score change, reduced if the player owns a matching upgrade.
```

*Added so the text matches Figure 7:*

```diff
- 2. System displays its text.
+ 2. System displays its text and real-world explanation, and the player acknowledges it.
- 4. System records the effect and returns control to the turn.
+ 4. System discards the card, refreshes the player's status and returns control to the turn.
```

---

## 3.1 UML Class Diagram (Analysis Model)

Caption added under the diagram placeholder:

```diff
  [Insert UML class diagram.]
+ Figure 3. UML class diagram (analysis model) for Belfast Greenopoly, showing the three environmental indicators held by Player.
```

Description paragraph (original, then final):

```diff
- Game coordinates the overall session, current turn and end condition. Player stores a player name, token position, money, ownership and environmental score. Board contains the ordered spaces. BoardSpace provides shared information and behaviour for a location on the board, while PropertySpace and TransportSpace represent specialised purchasable spaces. Card represents a deck item, with climate-event and community-action cards providing different effects. Dice generate movement values. DevelopmentUpgrade represents an improvement that can change a property's level, fee and environmental effect.
+ Figure 3 shows the analysis class diagram. Game coordinates the session: it is composed of two to four Players, the Board, the Dice and two Decks, and it runs each turn and checks the end condition. Player holds a name, board position, money and three environmental indicators (carbon-impact, sustainability and climate-resilience scores, where higher is better); money may go negative. Board holds an ordered sequence of BoardSpaces. BoardSpace is abstract and is specialised into OwnableSpace (abstract; price, fee and owner), CardSpace and SpecialSpace. OwnableSpace is specialised into PropertySpace, which belongs to a DistrictGroup, and TransportSpace, four of which form a TransportNetwork. A Card has a kind, title, real-world explanation, and money and indicator effects; its effect is reduced if the player owns a matching upgrade. Climate Event and Community Action cards are kept in two Decks. GameView is the boundary class between the players and the game: it passes their input to Game and displays the board, dialogs and results. Dice generate movement values. PropertySpace and TransportNetwork realise the Upgradeable interface. A SustainableUpgrade defines an upgrade's cost and effects, and can change a property or the transport network's level, fee and each of the three environmental indicators.
```

---

## 3.2 UML Sequence Diagrams

```diff
  3.2.1 Take Turn
- [Insert sequence diagram and commentary.]
+ Figure 4. Take Turn. Game rolls the Dice, moves the active Player and calls land() on the space, which leads to a purchase offer, a fee, a card or a special effect. The player may then make any number of upgrades before ending the turn.
```

```diff
  3.2.2 Purchase Development
- [Insert sequence diagram and commentary.]
+ Figure 5. Purchase Development. Game offers the unowned space at its price. If the player buys and can afford it, Game takes payment and sets them as owner; if they decline or can't afford it, nothing changes (NFR4).
```

```diff
  3.2.3 Upgrade Sustainable Infrastructure
- [Insert sequence diagram and commentary.]
+ Figure 6. Upgrade Sustainable Infrastructure. Game checks ownership, lists the available upgrades, and for a chosen, affordable one takes payment, raises the asset's level and fee, and updates the three indicators.
```

```diff
  3.2.4 Draw and Resolve Card
- [Insert sequence diagram and commentary.]
+ Figure 7. Draw and Resolve Card. The CardSpace draws from its deck, reshuffling if empty. Game shows the card's explanation; the card then applies its effects, reduced if the player owns a matching upgrade, and is discarded.
```

---

## References (converted to one style: IEEE)

```diff
- [1] Belfast City Council (2025), Belfast Net Zero Neighbourhood Framework.
+ [1] Belfast City Council, "Belfast Net Zero Neighbourhood Framework," 2025. [Online]. Available:
- [2] NISRA / DAERA (2026), Northern Ireland Greenhouse Gas Inventory 1990–2024.
+ [2] NISRA and DAERA, "Northern Ireland Greenhouse Gas Inventory 1990–2024: Statistical bulletin," 2026. [Online]. Available:
- [3] Belfast City Council Climate and City Resilience Committee (10 April 2025), meeting minutes.
+ [3] Belfast City Council Climate and City Resilience Committee, "Meeting minutes," Apr. 10, 2025. [Online]. Available:
- [4] Northern Ireland Assembly (20 September 2024), AQW 14386/22-27, climate education in schools.
+ [4] Northern Ireland Assembly, "AQW 14386/22-27: Climate education in schools," Sep. 20, 2024. [Online]. Available:
- [5] Supporting secondary students' climate change learning and motivation using novel data and data visualizations (2024), Contemporary Educational Psychology, 78, 102285.
+ [5] I. Thacker, "Supporting secondary students' climate change learning and motivation using novel data and data visualizations," Contemporary Educational Psychology, vol. 78, 2024, Art. no. 102285. [Online]. Available:
- [6] United Nations, Sustainable Development Goal 13: Climate Action.
+ [6] United Nations, "Sustainable Development Goal 13: Climate Action," n.d. [Online]. Available:
- [7] Translink, Glider service information.
+ [7] Translink, "Glider service information," n.d. [Online]. Available:
```
*URLs are unchanged and follow each entry. Author for [5] taken from the DOI's Crossref record.*

---
