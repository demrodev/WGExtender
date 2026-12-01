# Third-party notices

WGExtender is licensed under the GNU General Public License v3.0. The following
third-party code is included in this distribution under its own license.

## WorldGuardExtraFlags

- Project: WorldGuardExtraFlags
- Author: isokissa3 and contributors
- Source: https://github.com/aromaa/WorldGuardExtraFlags
- License: MIT
- Copyright: Copyright (c) 2016 isokissa3

WGExtender includes an adapted copy of the WorldGuardExtraFlags custom flag
definitions, flag helpers, session handlers, listener integrations and command
utilities. The adapted code is located under
`src/main/java/me/demro/wgextender/extraflags` and is used only when the original
WorldGuardExtraFlags plugin is not installed. If WorldGuardExtraFlags is present,
WGExtender uses the flags and handlers provided by that plugin instead of
registering duplicates.

The following custom flags are provided by the adapted module:

- `teleport-on-entry`, `teleport-on-exit`
- `command-on-entry`, `command-on-exit`
- `console-command-on-entry`, `console-command-on-exit`
- `walk-speed`, `fly-speed`, `fly`
- `keep-inventory`, `keep-exp`
- `chat-prefix`, `chat-suffix`
- `blocked-effects`, `give-effects`
- `godmode`, `respawn-location`, `join-location`
- `worldedit`, `frostwalker`, `nether-portals`
- `play-sounds`, `glide`, `chunk-unload`, `item-durability`

### MIT License

```text
MIT License

Copyright (c) 2016 isokissa3

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```
