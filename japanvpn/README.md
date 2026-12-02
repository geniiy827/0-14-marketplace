# Japan VPN — server catalogue

This directory is the server-discovery specification for the Japan VPN Android client.

## Live source

Use the official VPN Gate CSV feed at:

`https://www.vpngate.net/api/iphone/`

The feed is dynamic. Do not treat the sample entries in `servers.json` as permanent endpoints: refresh the feed before every server-list view or after a failed connection, then keep only rows where `CountryShort == "JP"`.

CSV columns begin with:

`HostName,IP,Score,Ping,Speed,CountryLong,CountryShort,NumVpnSessions,Uptime,TotalUsers,TotalTraffic,LogType,Operator,Message,OpenVPN_ConfigData_Base64`

The API feed may evolve; parse by the header row, not fixed column offsets. The full VPN Gate server page also exposes SoftEther TCP/UDP, OpenVPN TCP/UDP and MS-SSTP support/ports. A server being listed does not prove it is reachable from a particular ISP.

## Ranking

Rank currently responding Japan servers using:
1. Reachability check from the device (highest priority).
2. Measured ping from the device (lower is better).
3. Reported throughput and uptime (higher is better).
4. Current session count as a congestion hint (lower is generally better).

Use labels:
- ⭐ Best: reachable now, low measured ping, strong throughput.
- ⚡ Fast: reachable and high throughput.
- 🟢 Available: reachable, but not among the top-ranked.
- ⚠️ Unstable: repeated timeout or handshake failures.

Never label a server "working in Russia" based only on VPN Gate's global statistics. The user's own network must perform the reachability and handshake test.

## Protocol preference

Prefer SoftEther SSL-VPN or MS-SSTP where supported; both have different handshakes from ordinary OpenVPN UDP profiles. SoftEther's UDP/RUDP mode is not the same as OpenVPN UDP. Fall back between supported protocols only after a failed handshake, not just a failed ping.

VPN Gate is volunteer-operated. Operators may log traffic; VPN Gate's public server table reports a two-week logging policy for the sample servers below. Do not use these volunteer relays for banking, passwords, or other sensitive activity.

## Sample live snapshot

See `servers.json` for a dated snapshot. The live CSV feed remains authoritative.
