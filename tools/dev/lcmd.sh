#!/bin/bash
# runs server commands (one per argument) as the first player with permission 4 via js.sh
cd "$(dirname "$0")/../.." || exit 1
code='var sp=server.getPlayerList().getPlayers().get(0); server.execute(function(){ var src=sp.createCommandSourceStack().withPermission(4); '
for c in "$@"; do code="$code server.getCommands().performPrefixedCommand(src, \"$c\");"; done
code="$code }); 'ok'"
tools/dev/js.sh "$code"
