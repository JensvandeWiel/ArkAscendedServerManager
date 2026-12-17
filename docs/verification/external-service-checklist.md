# External-service mock verification checklist

Generated from verification matrix; these options are URLs/endpoints/webhooks. Verify request/fetch behavior against a local mock HTTP service (no external network needed) and never claim gameplay V3.

| Option | Location | Checklist |
|---|---|---|
| `CustomNotificationURL` (`#customnotificationurl`) | Command line options | [ ] Point option at local mock HTTP endpoint; start server; confirm request path/headers/response handling/log outcome |
| `AdminListURL` (`#adminlisturl`) | Configuration Files > GameUserSettings.ini > [ServerSettings] | [ ] Point option at local mock HTTP endpoint; start server; confirm request path/headers/response handling/log outcome |
| `BadWordListURL` (`#badwordlisturl`) | Configuration Files > GameUserSettings.ini > [ServerSettings] | [ ] Point option at local mock HTTP endpoint; start server; confirm request path/headers/response handling/log outcome |
| `BadWordWhiteListURL` (`#badwordwhitelisturl`) | Configuration Files > GameUserSettings.ini > [ServerSettings] | [ ] Point option at local mock HTTP endpoint; start server; confirm request path/headers/response handling/log outcome |
| `BanListURL` (`#banlisturl`) | Configuration Files > GameUserSettings.ini > [ServerSettings] | [ ] Point option at local mock HTTP endpoint; start server; confirm request path/headers/response handling/log outcome |
| `CosmeticWhitelistOverride` (`#cosmeticwhitelistoverride`) | Configuration Files > GameUserSettings.ini > [ServerSettings] | [ ] Point option at local mock HTTP endpoint; start server; confirm request path/headers/response handling/log outcome |
| `CustomDynamicConfigUrl` (`#customdynamicconfigurl`) | Configuration Files > GameUserSettings.ini > [ServerSettings] | [ ] Point option at local mock HTTP endpoint; start server; confirm request path/headers/response handling/log outcome |
| `CustomLiveTuningUrl` (`#customlivetuningurl`) | Configuration Files > GameUserSettings.ini > [ServerSettings] | [ ] Point option at local mock HTTP endpoint; start server; confirm request path/headers/response handling/log outcome |
