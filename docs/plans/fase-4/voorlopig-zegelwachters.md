# Zegelwachters — voorlopige keuzes (bevestigen bij de teststop)

Samengevoegd door WINT uit `W0.md`–`W4.md`. Bij elk punt staat wat er nu gebouwd is; getallen staan in de config.

## Gedeeld (alle wachters, W0)
1. Wie later binnenkomt (parel, elytra, over de muur) wordt naar de uitgang gezet.
2. Credit voor iedereen die meedeed en niet stierf, ook wie uitgeworpen of uitgelogd is.
3. HP-schaling volgt het aantal vechters dat nu binnen is (zoals de Nightmares): sterft er een, dan zakt het maximum mee.
4. Niemand meer binnen maar niet dood: na 15 s opgegeven (`absentSeconds`); allemaal dood of uitgeworpen: na 2 s.
   Zo ook na een serverherstart midden in een gevecht: na 15 s zonder vechter hersteld, de wachter genezen en slapend
   (WINT-test 2026-12-09).
5. Na winst herstelt de arena na 8 s en staat er weer een beeld.
6. XP per speler 100 / 160 / 240 / 320; pantser 6 / 8 / 10 / 10; aanval 12 / 15 / 18 / 20.
7. De voorpoort van een tempel kijkt standaard naar het midden van de wereld.
8. Op Vredig weigert de sokkel het sleutelmateriaal (er gaat niets verloren).

## De Sluierwachter (1→2, W1)
9. In de put liggen aan beide uiteinden trappen, zodat wie valt eruit kan klimmen (de plaat zegt alleen "valschade").
10. Boven de put blijft de wachter op vloerhoogte zweven (hij ís de mist); hij valt er niet in.
11. Voorpoort met klokkentoren aan de voorkant, achterpoort zonder toren; de geul loopt langs de grens.
12. Kern in fase 3: na de slam blijft hij ~2 s gebogen met de kern op ~3 blok (zwaardbereik); staand ~6 blok (boog).
    Sinds M1 volgt de kern de gemeten slam-pose (midden ~4 blok hoog); de motion-keuzes van de Sluier (raakmodel,
    strings, rugveeg, verschijnen) staan in `M1.md` onder "Voorlopig".
13. De lantaarnflits verblindt alleen bij zichtlijn (achter een zuil ben je veilig).
14. In de mist van fase 2 opent de mist even als zijn lantaarn vóór de slag opvlamt; buiten sokkellicht is hij half
    doorzichtig.
14a. Via de aardverschuiving in de achterhoek kom je op de galerij en kun je het hof in springen (dan doe je mee), niet
    terug omhoog. Alternatief: de bovenrand dichtmaken.
14b. Hof 14 blokken onder het maaiveld; de geul begint ~80 blokken van het midden.
14c. Plek: de vlakste droge plek langs de grens (seed-vast, 288 kandidaten); de zoektocht kost ~27 s en gebeurt één keer
    per wereld (bij het aanmaken). Een kortere zoektocht verschuift het klooster per seed (zie `WINT.md`, open vraag 1).

## De Zonnewachter (2→3, W2)
15. Zegelhart: eigen hitbox voor de borst, 4,4–7,4 blok hoog (met een sprong te raken), verdoofd lager (2,4); ×2 alleen als
    het bloot ligt.
16. Fase 3 ruimt de duinen op; de dauwgolf werkt vanaf fase 2.
17. Het beeld kijkt naar de tempelhal; gevel aan de wereldmiddenkant, kloof naar buiten (vulkanen).
18. Ingangen: de kloof (poort Z), of van boven twee trappen in de westwand, galerij en hal (poort N). Een uitgeworpen speler
    landt achter poort Z. Poorten sluiten als traliehek met zand erachter.
19. Aantal en plek van de zandpieken (12) en bereik van zwaai (14) en windstoot (0,9 × vloerstraal) zijn meegeschaald met
    de grotere arena.
    Sinds M2 volgt de zwaai de gemeten glaivebaan (punt ~9–11 blok) in plaats van een vast bereik; de motion-keuzes van
    de Zon (string, pauzes, achterwaartse stoot, raakmodel) staan in `M2.md` onder "Voorlopig".

## De Asgezworene (3→4, W3)
20. Lavaring 2 breed, kruis 1 breed (de plaat tekent 1; te makkelijk te springen).
21. Zegelhart: ×2 alleen voor treffers van voren.
22. De vloer in fase 3 wordt een eigen tijdelijk blok `wet_basalt` (glad), textuur = gladde basalt.
23. Maten bij Ø 55: poorten 7 en 11 breed, zuilen 3×3, greepbereik 40, bellen straal 4,5.
24. Aanvalsritme en schade: zie `[warden_ashsworn]`.
    Sinds M3 volgen veeg en draai-slag het gemeten zwaard (punt ~7,5–9 blok) en loopt de schokgolf van de slag uit de
    bladpunt; de motion-keuzes (draai-slag, strings, pauzes, raakmodel) staan in `M3.md` onder "Voorlopig".
25. Aswolk dunner gemaakt (was zicht 8: onleesbaar); minder en lagere particles bij alle aanvallen.
26. De buitenring is op vier plekken ingestort; de binnenarena en podiummuur zijn gaaf.

## De Ontbonden Wachter (4→5, W4)
27. Sokkellicht: één bundel tegelijk, wisselt elke 8 s; ×2 voor wie bij die sokkel staat (≤ 7) of tussen sokkel en wachter
    (±24°). Stapelt niet met het zegelslot.
28. Het zegelslot is alleen in fase 3 op zichzelf ×2; in fase 1–2 telt alleen de bundel (op 7 blok hoog is het slot niet
    met een zwaard te raken).
29. Uitworp = uit dit gevecht (credit blijft); valt iedereen, dan reset het gevecht.
30. De ophaalbrug gaat rij voor rij op tijdens het ontwaken; de poort wordt dichte donkere eik.
31. Tempelblokken: tidestone (verweerd, jade ingelegd) overgaand in corrupted, voidstone en glitch; `sky_glass` als zegel.
32. Plek: standaard-seedplek op de grens (poort naar het wereldmidden); hoogte = middenwaarde van het terrein rond de put.
33. Geluiden en particles zijn vanilla-placeholders.

## De Ontbonden Wachter, motion (M4, 2026-12-09)
Details in `docs/plans/fase-4/M4.md` ("Voorlopig").
34. Zwaardboog laag (enkel- tot borsthoogte, 6–8,75 blok); dichterbij gaat het blad over je heen en kiest hij vooral de
    mantelgolf.
35. Fase 2 houdt hij 6,5–8,5 blok afstand (`driftStop`/`driftGo`), zodat de boog raakt.
36. Fase-2/3-aanvallen zijn gegenereerde varianten (`_drift`, `_sunk`) van de staande clips.
37. De slag uit de put met één hand (de linker houdt de rand vast); het zwaard staat 30–42 vast in de vloer.
38. De kettingen verdwijnen op tick 35 van het ontbinden (na de zwiep), niet op 30.
39. Platforms vallen per kolom van buiten naar binnen over 8 t, 1 op 3 vloerblokken zichtbaar; de rand brokkelt 20 t eerder.
40. Plaatworp uit de hand zonder plaat-bone; de baanplaat krimpt nog niet (backlog).

## Motion, alle vier (INT-M, 2026-12-10)
Alle voorlopige motion-keuzes van MB-S, MB-C en M1–M4 staan verzameld (49 punten, met bron) in
`docs/plans/fase-4/INT-M.md` onder "Voorlopige motion-keuzes voor de teststop"; de details en alternatieven blijven
in de planbestanden.
