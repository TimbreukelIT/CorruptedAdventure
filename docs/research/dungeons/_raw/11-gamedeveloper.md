# Bron-uittreksel: Game Developer-artikelen (bossaanvallen, readability, telegraphing)

- **Opgehaald:** 2026-12-09 met `curl` (script-User-Agent), HTML → tekst. Alle vier volledig leesbaar.
- Parafrase tenzij tussen aanhalingstekens (≤15 woorden).

## A. "Anatomy of an Enemy Attack in Dark Souls 3", Jerry Zhang, 2022-05-31
https://www.gamedeveloper.com/game-platforms/anatomy-of-an-enemy-attack-in-dark-souls-3
- Algemeen: drie fasen (Anticipation, Attack, Recovery). De auteur splitst DS3 in **vijf** fasen (via Eric Jacobus' analyse van
  Demon's Souls en Kabuki-poses), voorbeeld Black Knight-zwaai:
  1. **Opening Pose**: van idle naar opening; telegrafeert de aanval.
  2. **Attack Signal**: overgang naar de aanval, hitbox nog niet actief; speler let op de boog van het wapen.
  3. **Attack**: hitbox actief.
  4. **End Pose**: einde van de aanval; gevolgd door Return of geannuleerd in een volgende move.
  5. **Return**: terug naar idle; meestal het **Window of Opportunity (WoO)**, meestal de langste fase.
- Reactiemodel (Card, Moran & Newell 1986, Model Human Processor): waarnemen ~100 ms (50-200), denken ~70 ms (30-100),
  handelen ~70 ms (25-170). Nieuwe moves kosten langer.
- Input-respons 50-100 ms voelt strak (Mick West); > 100 ms merkbaar, ~200 ms traag. Gemeten DS3: ~60-100 ms.
- Ontwerpregels (feit uit artikel):
  - Opening Pose: herkenbaar silhouet, gewicht en traagheid; meerdere aanvallen delen bijna dezelfde opening met andere duur,
    onderscheid via nuance + SFX/VFX.
  - **Attack Signal + Attack samen minstens 340 ms** (langer voor nieuwe moves). DS3 gaat bij enkele zwakke vijanden bewust
    onder 340 ms, gecompenseerd doordat die makkelijk te staggeren zijn.
  - Attack: hitbox actief in **2-4 frames**; hitboxes zijn vaak meerdere keren groter dan het wapen (anders missen ze tussen frames en
    breekt de "power fantasy"); risico voor leesbaarheid.
  - End Pose als **bait: minstens 240 ms**; vóór Return/WoO: **minstens 170 ms** zodat de speler het einde herkent.
  - Hoe minder vaak een aanval in Return eindigt, hoe moeilijker. Kortere Return = moeilijker.
- Ook: SFX is belangrijk; spelers onthouden ritme op geluid ("blindfolded boss challenges").

## B. "Designing for Difficulty: Readability in ARPGs", Alex Kubodera (Death's Gambit), 2022-04-19
https://www.gamedeveloper.com/game-platforms/designing-for-difficulty-readability-in-arpgs
- Readability = **telegraphing** (wat ervoor gebeurt) + **expectations** (wat erna gebeurt); grootste invloed op frustratie.
- Spelers "chunken" patronen tot spiergeheugen; te snel nieuwe patronen = verveling, te veel onoplosbare = opgeven.
- Expectations: consistente visuele taal (voorbeeld: rood gloeiende hamer = niet te blokkeren); schade moet passen bij het gevoel van
  gevaar. Sekiro's 危-symbool als "crutch" voor gevaarlijke aanvallen.
- Moeilijkheid verhogen zonder readability op te geven: patronen aaneenrijgen/timing veranderen (na fasewissel), **WoO verkorten**
  (wachttijd evenredig met WoO houden), modifiers (element, bereik), snelheid, partner, kloon, timer, resource-management.
- **Correctie:** de anekdote "slam met 6 frames wind-up → 14 frames + geluid" staat **niet** in dit artikel (en niet in A of C).

## C. "Enemy Attacks and Telegraphing", Mike Stout, 2015-09-02
https://www.gamedeveloper.com/design/enemy-attacks-and-telegraphing
- Vijanden "stellen vragen" aan de speler; in een **Avoidance**-systeem moet de speler weten dát schade komt.
- Vóór de aanval een korte vertraging: "Okay, here I come... Can you avoid my damage?"; dan is het eerlijk.
- Telegraph via animatie (lange wind-up), bij projectielen vaker via VFX/SFX/voice (charge-up: deeltjes, zuiggeluid, flits).
- Contrast met **Attrition**-systemen (WoW, Diablo III), waar losse aanvallen weinig doen.

## D. "The Impact of Dark Souls on Boss Design", Josh Bycer, 2021-07-19
https://www.gamedeveloper.com/design/the-impact-of-dark-souls-on-boss-design
- Bevestigd: een Dark Souls-boss heeft normaal "at minimum five different attacks", plus nieuwe per fase.
