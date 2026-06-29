# Streaming Servers Registry

The following table lists all available streaming servers configured in OneFlix, including their ID support (IMDb/TMDB) and embed formats.

| Server Label | Server Key | IMDb Support | TMDB Support | Movie URL / Embed Pattern | TV URL / Embed Pattern |
| :--- | :--- | :---: | :---: | :--- | :--- |
| **IQSmart Games** | `iqsmartgames` | Yes | Yes | `https://streams.iqsmartgames.com/embed/movie/{IMDB_ID}?key=e11a7de...` | `https://streams.iqsmartgames.com/embed/tv/{TMDB_ID}/{season}/{episode}?key=e11a7de...` |
| **Videasy Player** | `videasy` | No | Yes | `https://player.videasy.to/movie/{TMDB_ID}` | `https://player.videasy.to/tv/{TMDB_ID}/{season}/{episode}?nextEpisode=true&autoplayNextEpisode=true&episodeSelector=true` |
| **PrimeSrc — Multi host** | `primesrc` | Yes | Yes | `https://primesrc.me/embed/movie?imdb={IMDB_ID}` / `?tmdb={TMDB_ID}` | `https://primesrc.me/embed/tv?imdb={IMDB_ID}&season={s}&episode={e}` |
| **XPlay — TMDB / IMDb** | `xplay` | Yes | Yes | `https://play.xpass.top/e/movie/{ID}` | `https://play.xpass.top/e/tv/{ID}/{season}/{episode}` |
| **Piexe — IMDb** | `piexe` | Yes | No | `https://piexe411qok.com/play/{IMDB_ID}` | N/A |
| **NextGen Cloud — TMDB / IMDb** | `nextgen` | Yes | Yes | `https://nextgencloudfabric.com/embed/movie/{ID}` | `https://nextgencloudfabric.com/embed/tv/{ID}/{season}/{episode}` |
| **NontonGo — TMDB / IMDb** | `nontongo` | Yes | Yes | `https://www.nontongo.win/embed/movie/{ID}` | `https://www.nontongo.win/embed/tv/{ID}/{season}/{episode}` |
| **MappleTV — TMDB** | `mappletv` | No | Yes | `https://mappletv.uk/watch/movie/{TMDB_ID}` | `https://mappletv.uk/watch/tv/{TMDB_ID}-{season}-{episode}` |
| **Vidfast — Auto play** | `vidfast` | Yes | Yes | `https://vidfast.pro/movie/{ID}?autoPlay=true` | `https://vidfast.pro/tv/{ID}/{season}/{episode}?autoPlay=true&nextButton=true&autoNext=true` |
| **VidCore — Auto play** | `vidcore` | Yes | Yes | `https://vidcore.net/movie/{ID}?autoPlay=true&theme={hex}` | `https://vidcore.net/tv/{ID}/{season}/{episode}?autoPlay=true&nextButton=true&autoNext=true&theme={hex}` |
| **Nxsha — Multi server** | `nxsha` | Yes | Yes | `https://nxsha.space/embed/movie/{ID}` | `https://nxsha.space/embed/tv/{ID}/{season}/{episode}` |
| **111movies — Ads free** | `111movies` | Yes | Yes | `https://111movies.net/movie/{ID}` | `https://111movies.net/tv/{ID}/{season}/{episode}` |
| **ScreenScape — Multi lang** | `screenscape` | Yes | Yes | `https://flix.screenscape.me/embed?type=movie&imdb={IMDB_ID}` | `https://flix.screenscape.me/embed?type=tv&imdb={IMDB_ID}&s={season}&e={episode}` |
| **VidNest — TMDB** | `vidnest` | No | Yes | `https://vidnest.fun/movie/{TMDB_ID}?server=gama` | `https://vidnest.fun/tv/{TMDB_ID}/{season}/{episode}?server=alfa&prevepisode=hide&nextepisode=hide` |
| **Vidout — Multi lang** | `vidout` | No | Yes | `https://watchout-player.netlify.app/movie/{TMDB_ID}` | `https://watchout-player.netlify.app/tv/{TMDB_ID}/S{season}/E{episode}` |
| **Peachify** | `peachify` | Yes | Yes | `https://peachyyy.com/embed/movie/{ID}` | `https://peachyyy.com/embed/tv/{ID}/{season}/{episode}` |
| **VidSrc.fyi** | `vidsrc_fyi` | Yes | Yes | `https://vidsrc.fyi/embed/movie/{ID}` | `https://vidsrc.fyi/embed/tv/{ID}/{season}/{episode}` |
| **VidSrc.mov** | `vidsrc_mov` | Yes | Yes | `https://vidsrc.mov/embed/movie/{ID}` | `https://vidsrc.mov/embed/tv/{ID}/{season}/{episode}` |
| **VidSrc.wtf — Multi Server** | `vidsrc_wtf_1` | Yes | Yes | `https://vidsrc.wtf/1/movie/{ID}?color={hex}` | `https://vidsrc.wtf/1/tv/{ID}/{season}/{episode}?color={hex}` |
| **VidSrc.wtf — Multi Language** | `vidsrc_wtf_2` | Yes | Yes | `https://vidsrc.wtf/2/movie/{ID}?color={hex}` | `https://vidsrc.wtf/2/tv/{ID}/{season}/{episode}?color={hex}` |
| **VidSrc.wtf — Multi Embeds** | `vidsrc_wtf_3` | Yes | Yes | `https://vidsrc.wtf/3/movie/{ID}?color={hex}` | `https://vidsrc.wtf/3/tv/{ID}/{season}/{episode}?color={hex}` |
| **VidSrc.wtf — Premium** | `vidsrc_wtf_4` | Yes | Yes | `https://vidsrc.wtf/4/movie/{ID}?color={hex}` | `https://vidsrc.wtf/4/tv/{ID}/{season}/{episode}?color={hex}` |
| **VidKing** | `vidking` | No | Yes | `https://www.vidking.net/embed/movie/{TMDB_ID}?autoPlay=true` | `https://www.vidking.net/embed/tv/{TMDB_ID}/{season}/{episode}?autoPlay=true` |
| **VidStorm** | `vidstorm` | Yes | Yes | `https://vidstorm.ru/movie/{ID}` | `https://vidstorm.ru/tv/{ID}/{season}/{episode}` |
| **VidLink Pro** | `vidlink` | No | Yes | `https://vidlink.pro/movie/{TMDB_ID}` | `https://vidlink.pro/tv/{TMDB_ID}/{season}/{episode}` |
| **Embed.su** | `embed_su` | Yes | Yes | `https://embed.su/embed/movie/{ID}` | `https://embed.su/embed/tv/{ID}/{season}/{episode}` |
| **VidSrc.su** | `vidsrc_su` | Yes | Yes | `https://vidsrc.su/embed/movie/{ID}` | `https://vidsrc.su/embed/tv/{ID}/{season}/{episode}` |
| **2Embed** | `2embed` | Yes | Yes | `https://www.2embed.cc/embed/{ID}` | `https://www.2embed.cc/embedtv/{ID}&s={s}&e={e}` |
| **2Embed — Mirror** | `2embed_skin` | Yes | Yes | `https://www.2embed.skin/embed/{ID}` | `https://www.2embed.skin/embedtv/{ID}&s={s}&e={e}` |
| **AutoEmbed** | `autoembed` | No | Yes | `https://player.autoembed.cc/embed/movie/{TMDB_ID}` | `https://player.autoembed.cc/embed/tv/{TMDB_ID}/{season}/{episode}` |
| **MultiEmbed** | `multiembed` | Yes | Yes | `https://multiembed.mov/directstream.php?video_id={ID}&tmdb=1` | `https://multiembed.mov/directstream.php?video_id={ID}&tmdb=1&s={season}&e={episode}` |
| **SmashyStream** | `smashystream` | Yes | Yes | `https://embed.smashystream.com/playere.php?imdb={IMDB_ID}` | `https://embed.smashystream.com/playere.php?imdb={IMDB_ID}&s={season}&e={episode}` |
| **MoviesAPI** | `moviesapi` | Yes | Yes | `https://moviesapi.club/movie/{ID}` | `https://moviesapi.club/tv/{ID}-{season}-{episode}` |
| **SuperEmbed** | `superembed` | Yes | Yes | `https://multiembed.mov/?video_id={ID}&tmdb=1` | `https://multiembed.mov/?video_id={ID}&tmdb=1&s={season}&e={episode}` |

*Note: `{ID}` represents dynamic routing to whichever ID (IMDb or TMDB) is available, prioritizing IMDb where applicable.*
