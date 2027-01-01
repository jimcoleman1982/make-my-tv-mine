# Make My TV Mine

**Five big buttons for the apps you actually use. A sixth for everything else.**

[Try the interactive demo](https://jimcoleman1982.github.io/make-my-tv-mine/) · [Give this to your AI agent](#let-your-ai-agent-set-it-up) · [Set it up yourself](SETUP.md)

**Here for the TV privacy follow-up?** [Check Anoki with your TV remote](https://jimcoleman1982.github.io/make-my-tv-mine/privacy/). You can check the setting and opt out without installing this app. There's also an [optional local checker](PRIVACY.md) for people already using ADB.

[![Simulated TV with five favorites, All apps and a phone remote. Click to try it.](demo/preview.png)](https://jimcoleman1982.github.io/make-my-tv-mine/)

Tap **Memories** in the demo, then try **Edit favorites**. The TV, remote and pictures are simulated. You can try everything in the browser without connecting to a TV.

## Let your AI agent set it up

Use a coding agent that can run commands on your computer. Copy the whole box below into a new conversation.

```text
Help me set up Make My TV Mine on my TV.
https://github.com/jimcoleman1982/make-my-tv-mine

Read README.md, AGENTS.md and SETUP.md first. Check compatibility,
then walk me through pairing. Show me the target TV and the plan.
Wait for my OK before installing. Keep my Home button unchanged.
Help me pick five favorite apps and show me how to undo it.
```

The agent can check your computer, build the app and walk you through installation. **You approve pairing on the TV** and confirm the right device. Enter any pairing code in the local pairing prompt. Your agent doesn't need your streaming passwords.

## What you get on the TV

Open **Make My TV Mine** from Apps. It has no sponsored row or autoplaying trailers. Your regular Home button still works.

| What you want | What to do |
| --- | --- |
| Put your favorite app first | Select **Edit favorites**, choose the first tile, pick an app and select **Done**. |
| Find another app | Select **All apps** to see installed apps that offer a TV launch screen. |
| Start a slideshow | Select **Photos** and choose pictures in the TV's picker, if available. Multiple photos shuffle and loop with a 10-second timer. |
| Pause or step through the show | Press **OK** to pause photos, **Left** or **Right** to step, and **Back** to exit. |
| Leave or remove the preview | Press **Home** to leave. To remove it, go to **Settings → Apps → Make My TV Mine → Uninstall**. |

The preview requests no Android permissions. It saves your favorites on the TV and reads only the images you pick for that session. After setup, the app works without a computer or AI subscription.

## Will it work on my TV?

Start with a **Google TV or Android TV** device running Android 8.0 or later that allows developer installation. You need a computer for setup. Some TVs lack a compatible photo picker or only allow one picture. You can still use the app grid. Roku, Samsung Tizen, LG webOS and Apple TV need different software.

**Tested on one Philips 4K TV running Android 11.** The starter installed and opened, Home returned to the existing launcher, and removal succeeded. Other models and the TV photo picker still need hands-on testing.

[Setup guide for Mac, Windows and Linux](SETUP.md) · [Standalone agent prompt](PROMPT.md) · [How the original project works](STORY.md)

## Why this exists

This grew out of a family TV project that started with a Christmas photo album. The next request was a screen with just the apps we use. Then came an iPhone remote, voice requests and a slideshow that mixes baby pictures from different years.

This first public version gives you the app grid, local photos and a guide for your agent. The phone remote in the demo illustrates the original project. The installable preview doesn't include phone control, cloud photo accounts, voice services or a replacement system launcher.

[MIT license](LICENSE) · Independent project, unaffiliated with Google or any TV manufacturer.
