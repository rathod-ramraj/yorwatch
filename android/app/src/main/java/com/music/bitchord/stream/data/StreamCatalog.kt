package com.music.ONEFLIX.stream.data

object StreamCatalog {

    val movieStudios = listOf(
        StudioItem(420, "Marvel Studios", "/hUzeosd33nzE5MCNsZxCGEKTXaQ.png", "movie"),
        StudioItem(2, "Walt Disney", "/wdrCwmRnLFJhEoH8GSfymY85KHT.png", "movie"),
        StudioItem(3, "Pixar", "/1TjvGVDMYsj6JBxOAkUHpPEwLf7.png", "movie"),
        StudioItem(174, "Warner Bros.", "/zhD3hhtKB5qyv7ZeL4uLpNxgMVU.png", "movie"),
        StudioItem(33, "Universal", "/8lvHyhjr8oUKOOy2dKXoALWKdp0.png", "movie"),
        StudioItem(4, "Paramount", "/gz66EfNoYPqHTYI4q9UEN4CbHRc.png", "movie"),
        StudioItem(5, "Columbia Pictures", "/71BqEFAF4V3qjjMPCpLuyJFB9A.png", "movie"),
        StudioItem(25, "20th Century", "/qZCc1lty5FzX30aOCVRBLzaVmcp.png", "movie"),
        StudioItem(41077, "A24", "/1ZXsGaFPgrgS6ZZGS37AqD5uU12.png", "movie"),
        StudioItem(1632, "Lionsgate", "/cisLn1YAUuptXVBa0xjq7ST9cH0.png", "movie"),
    )

    val tvNetworks = listOf(
        StudioItem(213, "Netflix", "/wwemzKWzjKYJFfCeiB57q3r4Bcm.png", "tv", preserveColor = true),
        StudioItem(2739, "Disney+", "/gJ8VX6JSu3ciXHuC2dDGAo2lvwM.png", "tv"),
        StudioItem(49, "HBO", "/tuomPhY2UtuPTqqFnKMVHvSb724.png", "tv"),
        StudioItem(1024, "Prime Video", "/ifhbNuuVnlwYy5oXA5VIb2YR8AZ.png", "tv"),
        StudioItem(2552, "Apple TV+", "/4KAy34EHvRM25Ih8wb82AuGU7zJ.png", "tv"),
        StudioItem(453, "Hulu", "/pqUTCleNUiTLAVlelGxUgWn1ELh.png", "tv"),
        StudioItem(3186, "Max", "/nm8d7P7MJNiBLdgIzUK0gkuEA4r.png", "tv"),
        StudioItem(3353, "Peacock", "/gIAcGTjYY18DDyXj54d6S6V3069.png", "tv"),
    )

    val movieGenres = listOf(
        Genre(28, "Action"),
        Genre(12, "Adventure"),
        Genre(16, "Animation"),
        Genre(35, "Comedy"),
        Genre(80, "Crime"),
        Genre(99, "Documentary"),
        Genre(18, "Drama"),
        Genre(10751, "Family"),
        Genre(14, "Fantasy"),
        Genre(27, "Horror"),
        Genre(9648, "Mystery"),
        Genre(10749, "Romance"),
        Genre(878, "Sci-Fi"),
        Genre(53, "Thriller"),
    )

    val tvGenres = listOf(
        Genre(10759, "Action & Adventure"),
        Genre(16, "Animation"),
        Genre(35, "Comedy"),
        Genre(80, "Crime"),
        Genre(99, "Documentary"),
        Genre(18, "Drama"),
        Genre(10751, "Family"),
        Genre(9648, "Mystery"),
        Genre(10765, "Sci-Fi & Fantasy"),
    )

    fun genreNameFor(id: Int): String? =
        (movieGenres + tvGenres).firstOrNull { it.id == id }?.name

    val browseCategories = listOf(
        CategoryCardData(
            id = "trending",
            name = "Trending",
            subtitle = "What Everyone is Watching Right Now",
            badge = "Hot This Week",
            backdropPath = "/1pdfLvkbY9ohJlCjQH2CZjjYVvJ.jpg",
            destination = CollectionDestination.Feed(FeedKind.TRENDING_ALL, "Trending Now"),
        ),
        CategoryCardData(
            id = "popular",
            name = "Popular Movies",
            subtitle = "Most Watched Films Worldwide",
            badge = "Top Hits",
            backdropPath = "/AaV1YIdWKnjAIAOe8UUKBFm327v.jpg",
            destination = CollectionDestination.Feed(FeedKind.POPULAR_MOVIES, "Popular Movies"),
        ),
        CategoryCardData(
            id = "top-rated",
            name = "Top Rated",
            subtitle = "Critically Acclaimed Cinema",
            badge = "Top Rated",
            backdropPath = "/dqK9Hag1054tghRQSqLSfrkvQnA.jpg",
            destination = CollectionDestination.Feed(FeedKind.TOP_RATED_MOVIES, "Top Rated Movies"),
        ),
        CategoryCardData(
            id = "latest",
            name = "Now Playing",
            subtitle = "New Releases & In Theatres",
            badge = "Fresh Releases",
            backdropPath = "/or06FN3Dka5tukK1e9sl16pB3iy.jpg",
            destination = CollectionDestination.Feed(FeedKind.NOW_PLAYING_MOVIES, "Now Playing"),
        ),
        CategoryCardData(
            id = "anime",
            name = "Anime & Animation",
            subtitle = "Shonen, Fantasy & Acclaimed Films",
            badge = "Animation",
            backdropPath = "/m4TUa2ciEWSlk37rOsjiSIvZDXE.jpg",
            destination = CollectionDestination.Genre(16, "Animation", "movie"),
        ),
        CategoryCardData(
            id = "tv-hits",
            name = "Popular Series",
            subtitle = "Binge-Worthy TV Shows & Dramas",
            badge = "All Series",
            backdropPath = "/uDgy6hyPd82kOHh6I95FLtLnj6p.jpg",
            destination = CollectionDestination.Feed(FeedKind.POPULAR_TV, "Popular TV Shows"),
        ),
    )

    val studioCategories = listOf(
        CategoryCardData(
            id = "netflix",
            name = "Netflix",
            subtitle = "Originals & Global Hits",
            logoPath = "/wwemzKWzjKYJFfCeiB57q3r4Bcm.png",
            preserveColor = true,
            backdropPath = "/56v2KjBlU4XaOv9rVYEQypROD7P.jpg",
            destination = CollectionDestination.StudioOrNetwork(213, "Netflix"),
        ),
        CategoryCardData(
            id = "disney-plus",
            name = "Disney+",
            subtitle = "Disney, Marvel, Star Wars & Pixar",
            logoPath = "/gJ8VX6JSu3ciXHuC2dDGAo2lvwM.png",
            backdropPath = "/fSCb3lzRbHknuKD7apdH4RYJLkc.jpg",
            destination = CollectionDestination.StudioOrNetwork(2739, "Disney+"),
        ),
        CategoryCardData(
            id = "hbo",
            name = "HBO",
            subtitle = "Iconic Prestige Series",
            logoPath = "/tuomPhY2UtuPTqqFnKMVHvSb724.png",
            backdropPath = "/z2yahl2uefxDCl0nogcRBstwruJ.jpg",
            destination = CollectionDestination.StudioOrNetwork(49, "HBO"),
        ),
        CategoryCardData(
            id = "prime-video",
            name = "Prime Video",
            subtitle = "Amazon Originals & Exclusives",
            logoPath = "/ifhbNuuVnlwYy5oXA5VIb2YR8AZ.png",
            backdropPath = "/7cqKGQMnNabzOpi7qaIgZvQ7NGV.jpg",
            destination = CollectionDestination.StudioOrNetwork(1024, "Prime Video"),
        ),
        CategoryCardData(
            id = "apple-tv",
            name = "Apple TV+",
            subtitle = "Apple Original Films & Series",
            logoPath = "/4KAy34EHvRM25Ih8wb82AuGU7zJ.png",
            backdropPath = "/1XDDXPXGiI8id7MrUxK36ke7gkX.jpg",
            destination = CollectionDestination.StudioOrNetwork(2552, "Apple TV+"),
        ),
        CategoryCardData(
            id = "marvel",
            name = "Marvel Studios",
            subtitle = "Marvel Cinematic Universe",
            logoPath = "/hUzeosd33nzE5MCNsZxCGEKTXaQ.png",
            backdropPath = "/7RyHsO4yDXtBv1zUU3mTpHeQ0d5.jpg",
            destination = CollectionDestination.StudioOrNetwork(420, "Marvel Studios"),
        ),
        CategoryCardData(
            id = "warner",
            name = "Warner Bros.",
            subtitle = "Blockbusters & DC Cinema",
            logoPath = "/zhD3hhtKB5qyv7ZeL4uLpNxgMVU.png",
            backdropPath = "/nMKdUUepR0i5zn0y1T4CsSB5chy.jpg",
            destination = CollectionDestination.StudioOrNetwork(174, "Warner Bros."),
        ),
    )

    val languageCategories = listOf(
        CategoryCardData("en", "English", "Hollywood & International", "EN", "/8rpDcsfLJypbO6vREc0547VKqEv.jpg", destination = CollectionDestination.Language("en", "English")),
        CategoryCardData("hi", "Hindi", "Bollywood & Indian Series", "हिन्दी", "/9Rj8l6gElLpRL7Kj17iZHrT5Zuw.jpg", destination = CollectionDestination.Language("hi", "Hindi")),
        CategoryCardData("te", "Telugu", "Tollywood Blockbusters", "తెలుగు", "/vB4h7p8P5i2jQ1z9c8mM0vN7t8y.jpg", destination = CollectionDestination.Language("te", "Telugu")),
        CategoryCardData("ta", "Tamil", "Kollywood Cinema", "தமிழ்", "/4XM8DUTQb3lhLemJC51Jx4a2EuA.jpg", destination = CollectionDestination.Language("ta", "Tamil")),
        CategoryCardData("ml", "Malayalam", "Acclaimed Mollywood", "മലയാളം", "/628Dep6AxEtDxjZoGP78TsOxYbK.jpg", destination = CollectionDestination.Language("ml", "Malayalam")),
        CategoryCardData("ja", "Japanese", "Anime & J-Cinema", "日本語", "/m4TUa2ciEWSlk37rOsjiSIvZDXE.jpg", destination = CollectionDestination.Language("ja", "Japanese")),
        CategoryCardData("ko", "Korean", "K-Dramas & Thrillers", "한국어", "/HIkGyp7b3s7g5d2x2bW5pG9x9s.jpg", destination = CollectionDestination.Language("ko", "Korean")),
        CategoryCardData("es", "Spanish", "Cine en Español", "Español", "/t9i5DKUQYF2c0w4d6z7tG9fT4rW.jpg", destination = CollectionDestination.Language("es", "Spanish")),
    )

    val genreCategories = listOf(
        CategoryCardData("action", "Action", "Explosive Thrills & Stunts", null, "/1pdfLvkbY9ohJlCjQH2CZjjYVvJ.jpg", destination = CollectionDestination.Genre(28, "Action", "movie")),
        CategoryCardData("comedy", "Comedy", "Laughs & Feel-Good Hits", null, "/ctMserH8g2SeOAnCw5gFjdQF8mo.jpg", destination = CollectionDestination.Genre(35, "Comedy", "movie")),
        CategoryCardData("drama", "Drama", "Compelling Stories", null, "/f1AQhx6ZfGhPZFTVKgxG91PhEYc.jpg", destination = CollectionDestination.Genre(18, "Drama", "movie")),
        CategoryCardData("scifi", "Sci-Fi", "Futures, Space & Tech", null, "/8rpDcsfLJypbO6vREc0547VKqEv.jpg", destination = CollectionDestination.Genre(878, "Sci-Fi", "movie")),
        CategoryCardData("horror", "Horror", "Supernatural & Chills", null, "/t5zCBSB5xMDKcDqe91qahCOUYVV.jpg", destination = CollectionDestination.Genre(27, "Horror", "movie")),
        CategoryCardData("thriller", "Thriller", "Suspense & Mind Games", null, "/4HodYYKEIsGOdinkGi2Ucz6X9i0.jpg", destination = CollectionDestination.Genre(53, "Thriller", "movie")),
        CategoryCardData("crime", "Crime", "Detectives & Heists", null, "/dqK9Hag1054tghRQSqLSfrkvQnA.jpg", destination = CollectionDestination.Genre(80, "Crime", "movie")),
        CategoryCardData("romance", "Romance", "Love Stories", null, "/b0Ej6fnXAP8fK75hlyi2jKqdhHz.jpg", destination = CollectionDestination.Genre(10749, "Romance", "movie")),
    )
}
