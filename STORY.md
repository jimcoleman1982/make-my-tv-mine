# From a Christmas album to a custom TV

The first goal was simple. Turn the TV on, leave it alone for a few minutes and see family pictures. A few evenings of using it turned up better questions. Why did one portrait have to share the screen with another? Could we see what year a picture was taken? Why did a 10-second slide last 16 seconds?

## What changed in the living room

| The request | How the home project handled it |
| --- | --- |
| A screen with just the apps we use | A TV launcher with five favorites and All apps. The TV supplies the icons. |
| Control it from a phone | A paired remote with a light background, large arrows, app shortcuts, keyboard input and a photo viewer. |
| “Show me babies” | A computer at home interprets a request. The TV uses a signed-in photo viewer to search, group matches by year and shuffle them. A saved channel can repeat the same search later. |
| Skip repeated pictures | The player checks item identity and compares small previews to catch additional copies. |
| Fix the long pauses | The first player waited 10 seconds and then started loading. Preparing one still ahead brought the measured interval close to 10 seconds on that TV. |
| Make the arrows work in streaming apps | Some apps needed directional key events. The fix had to be checked in the actual app. |

## Why start with a regular app?

The original TV needed device-specific settings, account sign-ins and a computer that stayed home for AI requests. A different TV may handle the Home button, standby and photo access differently. This starter gives your agent a working screen to customize without changing how you get back to your usual TV.

## Ideas for your own version

- Make the focused tile easier to see. Start with [Home.java](app/src/Home.java) and the [navigation tests](app/tests/FavoritesTest.java).
- Adjust photo timing or add captions from metadata the user has chosen to share. See [Photos.java](app/src/Photos.java).
- Try a different remote layout in the [browser simulation](demo/). It has no connection to the TV. A real phone remote needs its own pairing, privacy and network design.

The home project's private accounts, custom remote service and personal library stay at home. Nothing in this repository needs access to them.
