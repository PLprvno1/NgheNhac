# Final measured results
01/12/2026.
- Demo functional 12/12 PASS (178.745s).
- Fresh Task10/12 playback regression 7/7 PASS (103.199s).
- Standard functional initial 8/9; corrected UI scrolling harness recheck 3/3 PASS (55.998s), includes Settings and recovery. E2E/other actions passed in initial Standard run; no combined fake 9/9 run.
- Unit: 66/66 each profile, no skipped/failures/errors.
- Lint: 0 errors, 5 warnings each.
- Room integrity ok, schema unchanged, every original PK retained. Original26 local tracks,2 playlists,22 entries,15 download tasks unchanged.
- Listening events119→163; all119 old rows unchanged. History13 rows retained,3 playedAt values updated by actual playback.
- Fixture playlists0, fixture tracks0.
- Snapshot restored byte-identically while app stopped; service may reserialize after Main opens.
- APK installed SHA matches final Demo;11 Task12A screenshots.
- Acceptance matrix15PASS/4PARTIAL/1NOT_TESTED. Overall PARTIAL for exhaustive UI scope; main local E2E PASS.
