# Client-only manual verification checklist

Generated from verification matrix; these options are loaded server-side but their V3 effect is client-side (HUD, visual, audio, MOTD, camera). They are **not server-verifiable**; check them with a real ASA client before claiming client-side behavior.

| Option | Location | Checklist |
|---|---|---|
| `bDisablePhotoMode` (`#bdisablephotomode`) | Configuration Files > Game.ini | [ ] Connect real client; toggle option; confirm expected client-side effect |
| `PhotoModeRangeLimit` (`#photomoderangelimit`) | Configuration Files > Game.ini | [ ] Connect real client; toggle option; confirm expected client-side effect |
| `Duration` (`#duration`) | Configuration Files > GameUserSettings.ini > [MessageOfTheDay] | [ ] Connect real client; toggle option; confirm expected client-side effect |
| `Message` (`#message`) | Configuration Files > GameUserSettings.ini > [MessageOfTheDay] | [ ] Connect real client; toggle option; confirm expected client-side effect |
| `AllowHitMarkers` (`#allowhitmarkers`) | Configuration Files > GameUserSettings.ini > [ServerSettings] | [ ] Connect real client; toggle option; confirm expected client-side effect |
| `AllowThirdPersonPlayer` (`#allowthirdpersonplayer`) | Configuration Files > GameUserSettings.ini > [ServerSettings] | [ ] Connect real client; toggle option; confirm expected client-side effect |
| `DisablePvEGamma` (`#disablepvegamma`) | Configuration Files > GameUserSettings.ini > [ServerSettings] | [ ] Connect real client; toggle option; confirm expected client-side effect |
| `DontAlwaysNotifyPlayerJoined` (`#dontalwaysnotifyplayerjoined`) | Configuration Files > GameUserSettings.ini > [ServerSettings] | [ ] Connect real client; toggle option; confirm expected client-side effect |
| `EnablePvPGamma` (`#enablepvpgamma`) | Configuration Files > GameUserSettings.ini > [ServerSettings] | [ ] Connect real client; toggle option; confirm expected client-side effect |
| `globalVoiceChat` (`#globalvoicechat`) | Configuration Files > GameUserSettings.ini > [ServerSettings] | [ ] Connect real client; toggle option; confirm expected client-side effect |
| `PreventSpawnAnimations` (`#preventspawnanimations`) | Configuration Files > GameUserSettings.ini > [ServerSettings] | [ ] Connect real client; toggle option; confirm expected client-side effect |
| `ProximityChat` (`#proximitychat`) | Configuration Files > GameUserSettings.ini > [ServerSettings] | [ ] Connect real client; toggle option; confirm expected client-side effect |
| `ServerCrosshair` (`#servercrosshair`) | Configuration Files > GameUserSettings.ini > [ServerSettings] | [ ] Connect real client; toggle option; confirm expected client-side effect |
| `ServerForceNoHUD` (`#serverforcenohud`) | Configuration Files > GameUserSettings.ini > [ServerSettings] | [ ] Connect real client; toggle option; confirm expected client-side effect |
| `ShowFloatingDamageText` (`#showfloatingdamagetext`) | Configuration Files > GameUserSettings.ini > [ServerSettings] | [ ] Connect real client; toggle option; confirm expected client-side effect |
| `ShowMapPlayerLocation` (`#showmapplayerlocation`) | Configuration Files > GameUserSettings.ini > [ServerSettings] | [ ] Connect real client; toggle option; confirm expected client-side effect |
| `SessionName` (`#sessionname`) | Configuration Files > GameUserSettings.ini > [SessionSettings] | [ ] Connect real client; toggle option; confirm expected client-side effect |
