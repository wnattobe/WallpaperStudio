package com.wallpaperstudio.app.museum.sources

/**
 * The National Gallery of Art publishes its Open Access catalog as CSV dumps
 * (`objects.csv` + `published_images.csv`) rather than a search API, and those
 * files are ~80 MB each — far too heavy to fetch on a phone just to browse.
 *
 * This file is therefore a verified extract of the official NGA open-data dump:
 * object id, image UUID, title, artist, date, medium and dimensions were copied
 * verbatim from those CSV files for paintings whose
 * `published_images.openaccess` flag is 1. Nothing here is invented, and every
 * image URL is derived from the museum's own IIIF base URL
 * (`https://api.nga.gov/iiif/<uuid>`) that the dump contains.
 *
 * Image bytes are still fetched on demand from NGA; only this small metadata
 * index ships with the app. To regenerate it, repeat the CSV join against
 * https://github.com/NationalGalleryOfArt/opendata.
 */
object NationalGalleryIndex {

    data class Entry(
        val objectId: String,
        val uuid: String,
        val title: String,
        val artist: String,
        val date: String,
        val medium: String,
        val dimensions: String
    )

    val entries: List<Entry> = listOf(
        Entry("52186", "c6780a7f-2720-433c-9562-552c996c6d04", "Argenteuil", "Claude Monet", "c. 1872", "oil on canvas", "overall: 50.4 x 65.2 cm (19 13/16 x 25 11/16 in.)  framed: 70.8 x 85.7 x 8.3 cm (27 7/8 x 33 3/4 x 3 1/4 in.)"),
        Entry("178254", "98e60cb0-0cd5-42ec-8e2f-373104b12e3f", "The Willows", "Claude Monet", "1880", "oil on canvas", "overall: 66.68 × 81.92 cm (26 1/4 × 32 1/4 in.)  framed: 90.49 × 106.05 × 9.53 cm (35 5/8 × 41 3/4 × 3 3/4 in.)"),
        Entry("72328", "bef8c58d-15ae-4649-b2ff-ae0ead24714e", "Roses", "Vincent van Gogh", "1890", "oil on canvas", "overall: 71 x 90 cm (27 15/16 x 35 7/16 in.)"),
        Entry("46626", "a2e6da57-3cd1-4235-b20e-95dcaefed6c8", "La Mousmé", "Vincent van Gogh", "1888", "oil on canvas", "overall: 73.3 x 60.3 cm (28 7/8 x 23 3/4 in.)  framed: 99 x 86.3 x 10.1 cm (39 x 34 x 4 in.)"),
        Entry("57514", "e5440a1c-a636-4f4f-a149-18c8bc6626b7", "The Loge", "Edgar Degas", "c. 1883", "oil on wood", "support: 12.7 x 21.9 cm (5 x 8 5/8 in.)  overall (support and wooden collar): 14 x 22.8 cm (5 1/2 x 9 in.)"),
        Entry("1157", "365b5dfe-d315-4c52-9fed-e68b307f9ac0", "The Races", "Edgar Degas", "1871-1872", "oil on wood", "overall: 26.6 x 35.1 cm (10 1/2 x 13 13/16 in.)  framed: 42.2 x 49.9 cm (16 5/8 x 19 5/8 in.)"),
        Entry("66429", "94413b0f-688f-4cf4-9a08-f52e836faab4", "The Fence", "Camille Pissarro", "1872", "oil on canvas", "overall: 37.8 x 45.7 cm (14 7/8 x 18 in.)  framed: 54.3 x 63.2 x 5 cm (21 3/8 x 24 7/8 x 1 15/16 in.)"),
        Entry("46529", "17dc4abd-c4dc-4dc5-b133-508d3e384f48", "The Bather", "Camille Pissarro", "1895", "oil on canvas", "overall: 35.3 x 27.3 cm (13 7/8 x 10 3/4 in.)  framed: 53.7 x 45.1 x 5.7 cm (21 1/8 x 17 3/4 x 2 1/4 in.)"),
        Entry("52227", "1c2440bb-63a8-434b-8cd9-8307226aa917", "Meadow", "Alfred Sisley", "1875", "oil on canvas", "overall: 54.9 x 73 cm (21 5/8 x 28 3/4 in.)  framed: 79.7 x 98.7 x 10.2 cm (31 3/8 x 38 7/8 x 4 in.)"),
        Entry("177090", "27baf3ca-13f4-43ae-a17c-9d50785f526f", "Marly-le-Roi", "Alfred Sisley", "c. 1875", "oil on canvas", "overall: 38.1 × 56.2 cm (15 × 22 1/8 in.)  framed: 69.22 × 87 × 12.7 cm (27 1/4 × 34 1/4 × 5 in.)"),
        Entry("46571", "51d16240-71d8-4332-8d8e-b5f1b211a06a", "The Loge", "Mary Cassatt", "c. 1878-1880", "oil on canvas", "overall: 79.8 x 63.8 cm (31 7/16 x 25 1/8 in.)  framed: 111.1 x 95.3 cm (43 3/4 x 37 1/2 in.)"),
        Entry("46570", "1d276dec-659b-498d-a603-71c97aa3452e", "Woman with a Fan", "Mary Cassatt", "c. 1878/1879", "oil on canvas", "overall: 85.5 x 65.1 cm (33 11/16 x 25 5/8 in.)  framed: 108.6 x 88.9 cm (42 3/4 x 35 in.)"),
        Entry("164968", "0531b959-f183-41ac-b321-e5a3f28c28f1", "Haystacks", "Georges Seurat", "c. 1882", "oil on wood", "overall: 15.88 × 24.77 cm (6 1/4 × 9 3/4 in.)"),
        Entry("164969", "2c2a7c71-6ddb-4edf-8564-e03f7c8a08f1", "Man with a Hoe", "Georges Seurat", "c. 1882", "oil on wood", "overall: 15.88 × 24.77 cm (6 1/4 × 9 3/4 in.)"),
        Entry("39758", "5fc5c211-bd9f-452e-856f-a5832fbb6f62", "The Bathers", "Paul Gauguin", "1897", "oil on canvas", "overall: 60.4 × 93.4 cm (23 3/4 × 36 3/4 in.)  framed: 73.66 × 105.73 × 7.9 cm (29 × 41 5/8 × 3 1/8 in.)"),
        Entry("46625", "1e92536c-e274-4c31-bbe9-cdb6aba6c162", "Self-Portrait", "Paul Gauguin", "1889", "oil on wood", "overall: 79.2 x 51.3 cm (31 3/16 x 20 3/16 in.)"),
        Entry("46437", "ea55879e-57f1-494d-9043-6dedb384bdc8", "A Lady Writing", "Johannes Vermeer", "c. 1665", "oil on canvas", "overall: 45 x 39.9 cm (17 11/16 x 15 11/16 in.)  framed: 68.3 x 62.2 x 7 cm (26 7/8 x 24 1/2 x 2 3/4 in.)"),
        Entry("60", "b705a403-3496-42e8-abf5-a37e34c32198", "Girl with the Red Hat", "Johannes Vermeer", "c. 1669", "oil on panel", "painted surface: 22.8 x 18 cm (9 x 7 1/16 in.)  support: 23.2 x 18.1 cm (9 1/8 x 7 1/8 in.)  framed: 40.3 x 35.6 x 4.4 cm (15 7/8 x 14 x 1 3/4 in.)"),
        Entry("1201", "b9d543b3-e55a-490c-b72e-5b038071bc9c", "The Mill", "Rembrandt van Rijn", "1645/1648", "oil on canvas", "overall: 87.6 x 105.6 cm (34 1/2 x 41 9/16 in.)  framed: 125.1 × 142.24 cm (49 1/4 × 56 in.)"),
        Entry("83", "daff38f5-b88f-47b3-af99-bd1b852af522", "Lucretia", "Rembrandt van Rijn", "1664", "oil on canvas", "overall: 120 x 101 cm (47 1/4 x 39 3/4 in.)  framed: 159.1 x 139.4 x 16.5 cm (62 5/8 x 54 7/8 x 6 1/2 in.)"),
        Entry("12131", "b567bff1-506c-4c08-9689-c801fc55a35e", "Bindo Altoviti", "Raphael", "c. 1515", "oil on panel", "overall: 59.7 x 43.8 cm (23 1/2 x 17 1/4 in.)  framed: 86.2 x 70.8 x 8.4 cm (33 15/16 x 27 7/8 x 3 5/16 in.)"),
        Entry("26", "f033a552-2901-4c21-95ed-93d13e598632", "The Alba Madonna", "Raphael", "c. 1510", "oil on panel transferred to canvas", "overall (diameter): 94.5 cm (37 3/16 in.)  framed (diameter x depth): 140.34 × 15.88 cm (55 1/4 × 6 1/4 in.)"),
        Entry("41593", "acf2ae83-872b-4aee-b927-22913c5d06c1", "Ranuccio Farnese", "Titian", "1541-1542", "oil on canvas", "overall: 89.7 x 73.6 cm (35 5/16 x 29 in.)  framed: 123.83 × 108.9 × 9.53 cm (48 3/4 × 42 7/8 × 3 3/4 in.)"),
        Entry("46144", "63988a66-b4cb-44b5-9c07-4a28dfe9f426", "Doge Andrea Gritti", "Titian", "c. 1546/1550", "oil on canvas", "overall: 133.6 x 103.2 cm (52 5/8 x 40 5/8 in.)  framed: 160.2 x 128.9 x 9.5 cm (63 1/16 x 50 3/4 x 3 3/4 in.)"),
        Entry("23", "b648ebba-7bc6-45ab-a41d-7fd20b0918ea", "Madonna and Child", "Sandro Botticelli", "c. 1470", "tempera on panel", "overall: 74.5 x 54.5 cm (29 5/16 x 21 7/16 in.)  framed: 113.7 x 94.9 x 8.6 cm (44 3/4 x 37 3/8 x 3 3/8 in.)"),
        Entry("21", "fb441731-b7ea-4972-a1f4-51184adaddc9", "Portrait of a Youth", "Sandro Botticelli", "c. 1482/1485", "tempera on poplar panel", "overall: 43.5 x 46.2 cm (17 1/8 x 18 3/16 in.)  framed: 60.3 x 50.5 x 4.4 cm (23 3/4 x 19 7/8 x 1 3/4 in.)"),
        Entry("33253", "b9047a35-7e24-45bc-bd99-ea19137bc724", "Laocoön", "El Greco", "c. 1610/1614", "oil on canvas", "overall: 137.5 × 172.5 cm (54 1/8 × 67 15/16 in.)  framed: 173.99 × 209.55 × 10.16 cm (68 1/2 × 82 1/2 × 4 in.)"),
        Entry("12204", "119e0e08-4971-4d2f-b618-02b6b97a03dd", "Saint Jerome", "El Greco", "c. 1610/1614", "oil on canvas", "overall: 168 x 110.5 cm (66 1/8 x 43 1/2 in.)  framed: 194.3 x 137.2 x 6.4 cm (76 1/2 x 54 x 2 1/2 in.)"),
        Entry("43625", "6e36d827-01f4-48ff-9495-dd603f8addc4", "Victor Guye", "Francisco Goya", "1810", "oil on canvas", "overall: 103.5 x 84.5 cm (40 3/4 x 33 1/4 in.)  framed: 133 x 111.1 x 7.6 cm (52 3/8 x 43 3/4 x 3 in.)"),
        Entry("46173", "b9d23370-fd60-4816-ac63-6974db1ce03f", "Don Antonio Noriega", "Francisco Goya", "1801", "oil on canvas", "overall: 102.6 x 80.9 cm (40 3/8 x 31 7/8 in.)  framed: 128.3 x 105.4 x 12.7 cm (50 1/2 x 41 1/2 x 5 in.)"),
        Entry("88", "9150722c-f34d-484b-aa58-4079c7e85850", "The Needlewoman", "Diego Velázquez", "c. 1640/1650", "oil on canvas", "overall: 74 x 60 cm (29 1/8 x 23 5/8 in.)  framed: 102.2 x 88.3 x 7.6 cm (40 1/4 x 34 3/4 x 3 in.)"),
        Entry("76", "b82f01d7-de9a-4e6d-8b9a-9660e290d60d", "Willem Coymans", "Frans Hals", "1645", "oil on canvas", "overall: 77 × 64 cm (30 5/16 × 25 3/16 in.)  framed: 102.24 × 89.85 × 7.62 cm (40 1/4 × 35 3/8 × 3 in.)"),
        Entry("1167", "cab68476-336a-4223-90fe-eb33ba2e5293", "Portrait of a Man", "Frans Hals", "1648/1650", "oil on canvas", "overall: 63.5 x 53.5 cm (25 x 21 1/16 in.)  framed: 92.4 x 81.3 x 9.2 cm (36 3/8 x 32 x 3 5/8 in.)"),
        Entry("172073", "555e69b1-fcf2-420b-8f00-d856e04c188f", "Madame du Barry", "Élisabeth Louise Vigée Le Brun", "1782", "oil on canvas", "overall: 114.94 × 89.54 cm (45 1/4 × 35 1/4 in.)  framed: 146.05 × 119.38 × 12.7 cm (57 1/2 × 47 × 5 in.)"),
        Entry("46113", "96140f3f-0521-47de-9d75-ed0b8b7d30f1", "Madame David", "Jacques-Louis David", "1813", "oil on canvas", "overall: 72.9 x 59.4 cm (28 11/16 x 23 3/8 in.)  framed: 93.6 x 79.7 x 9.5 cm (36 7/8 x 31 3/8 x 3 3/4 in.)"),
        Entry("46114", "9d8f80cf-7d2c-455a-9fb9-73e5ce2012b2", "The Emperor Napoleon in His Study at the Tuileries", "Jacques-Louis David", "1812", "oil on canvas", "overall: 203.9 × 125.1 cm (80 1/4 × 49 1/4 in.)  framed: 243.9 x 165.1 x 15.2 cm (96 x 65 x 6 in.)  framed weight: 63.957 kg (141 lb.)"),
        Entry("46509", "f58ba808-75c4-4508-ac30-4ecbc8b28f84", "Ulysses", "Jean-Auguste-Dominique Ingres", "1827", "oil on canvas on wood", "overall: 25.1 x 19.2 cm (9 7/8 x 7 9/16 in.)  framed: 43.2 x 37.5 x 4.4 cm (17 x 14 3/4 x 1 3/4 in.)"),
        Entry("32696", "f28d9a62-6775-47e1-9d7d-28cc9ecb7fac", "Madame Moitessier", "Jean-Auguste-Dominique Ingres", "1851", "oil on canvas", "overall: 147 x 100 cm (57 7/8 x 39 3/8 in.)  framed: 176.5 x 131.4 x 8.9 cm (69 1/2 x 51 3/4 x 3 1/2 in.)"),
        Entry("195132", "d12d7b5d-6e51-4e5a-af84-e55067bffc51", "Tiger and Snake", "Eugène Delacroix", "1862", "oil on canvas", "overall: 33.02 × 41.28 cm (13 × 16 1/4 in.)  framed: 41.75 × 49.21 × 7.94 cm (16 7/16 × 19 3/8 × 3 1/8 in.)"),
        Entry("89678", "3a81bf90-a961-468d-ae12-1d981e11247a", "A Horse Hitched to a Post", "Eugène Delacroix", "c. 1820", "oil on canvas", "overall: 19.4 x 21.3 cm (7 5/8 x 8 3/8 in.)  framed: 28.7 x 31.1 x 5.1 cm (11 5/16 x 12 1/4 x 2 in.)"),
        Entry("46583", "d46d5175-9925-4dbe-b36f-d21c28bd2260", "Agostina", "Jean-Baptiste-Camille Corot", "1866", "oil on canvas", "overall: 132.4 x 97.6 cm (52 1/8 x 38 7/16 in.)  framed: 173.7 x 138.4 cm (68 3/8 x 54 1/2 in.)"),
        Entry("195138", "64190215-4741-4d33-a20d-be79ef4202c1", "Landscape", "Jean-Baptiste-Camille Corot", "c. 1870/1875", "oil on canvas", "overall: 41.91 × 57.15 cm (16 1/2 × 22 1/2 in.)  framed: 57.15 × 72.39 × 5.4 cm (22 1/2 × 28 1/2 × 2 1/8 in.)"),
        Entry("35093", "3f06ff12-3da9-499e-976e-5f2361f7e2ff", "The Bather", "Jean-François Millet", "1846/1848", "oil on wood", "overall: 18.5 x 24.1 cm (7 5/16 x 9 1/2 in.)  framed: 32.9 x 38.7 x 5.4 cm (12 15/16 x 15 1/4 x 2 1/8 in.)"),
        Entry("46517", "1a0fe50c-1c07-4d12-b240-34552366ab63", "Leconte de Lisle", "Jean-François Millet", "c. 1840/1841", "oil on canvas", "overall: 117 x 81 cm (46 1/16 x 31 7/8 in.)  framed: 135.9 x 99.7 cm (53 1/2 x 39 1/4 in.)"),
        Entry("71503", "5f1692b3-d8ed-4a65-a4f5-281387550c8d", "Lake Lucerne", "Albert Bierstadt", "1858", "oil on canvas", "overall: 182.9 x 304.8 cm (72 x 120 in.)  framed: 235.3 x 359.4 x 17.2 cm (92 5/8 x 141 1/2 x 6 3/4 in.)"),
        Entry("166428", "b5657933-52bc-4bfa-9bb9-12ea235e7198", "Mount Corcoran", "Albert Bierstadt", "c. 1876-1877", "oil on canvas", "overall: 154.1 × 243.5 cm (60 11/16 × 95 7/8 in.)  framed: 214.9 × 302.3 × 21.6 cm (84 5/8 × 119 × 8 1/2 in.)"),
        Entry("166438", "a716d2d8-147d-4a90-b4cb-c7c98750dc95", "The Return", "Thomas Cole", "1837", "oil on canvas", "overall: 100.3 × 161.4 cm (39 1/2 × 63 9/16 in.)  framed: 132.7 × 194.6 × 15.2 cm (52 1/4 × 76 5/8 × 6 in.)"),
        Entry("166439", "dec22590-2c27-44e7-8a1a-e79a2e2b6e34", "The Departure", "Thomas Cole", "1837", "oil on canvas", "overall: 100.3 × 161.6 cm (39 1/2 × 63 5/8 in.)  framed: 133.4 × 194.6 × 15.9 cm (52 1/2 × 76 5/8 × 6 1/4 in.)"),
        Entry("166436", "4d6a4fa1-db74-4586-a753-9951bc5945a3", "Niagara", "Frederic Edwin Church", "1857", "oil on canvas", "overall: 101.6 × 229.9 cm (40 × 90 1/2 in.)  framed: 164.5 × 286.4 × 17.8 cm (64 3/4 × 112 3/4 × 7 in.)"),
        Entry("166437", "10dcd16f-7fc6-4ac4-a93c-f77be29b39ec", "Tamaca Palms", "Frederic Edwin Church", "1854", "oil on canvas", "overall: 67.9 × 91.3 cm (26 3/4 × 35 15/16 in.)  framed: 103.5 × 127.6 × 14.6 cm (40 3/4 × 50 1/4 × 5 3/4 in.)"),
        Entry("101282", "bee6f463-f1bb-4362-89e6-632afb7959b5", "View of Marshfield", "Martin Johnson Heade", "c. 1866/1876", "oil on canvas", "overall: 39.05 × 76.84 cm (15 3/8 × 30 1/4 in.)  framed: 76.2 × 114.3 × 13.97 cm (30 × 45 × 5 1/2 in.)"),
        Entry("50281", "8175e345-711c-463c-9192-9814abaac5b6", "Rio de Janeiro Bay", "Martin Johnson Heade", "1864", "oil on canvas", "overall: 45.5 x 91.1 cm (17 15/16 x 35 7/8 in.)  framed: 70.2 x 115.9 x 12.1 cm (27 5/8 x 45 5/8 x 4 3/4 in.)"),
        Entry("1096", "1f362a92-3658-4ec3-8817-29f3a84a31a0", "Jane Browne", "John Singleton Copley", "1756", "oil on canvas", "overall: 75.6 x 62.6 cm (29 3/4 x 24 5/8 in.)  framed: 89.2 x 76.5 x 5.1 cm (35 1/8 x 30 1/8 x 2 in.)"),
        Entry("45881", "5ca2c2cd-9fd0-49d7-b4dd-edfdda353874", "Epes Sargent", "John Singleton Copley", "c. 1760", "oil on canvas", "overall: 126.6 x 101.7 cm (49 13/16 x 40 1/16 in.)  framed: 144.8 x 118.1 cm (57 x 46 1/2 in.)"),
        Entry("994", "4e9f8ae3-d333-487c-8120-adeb9d4c84e9", "Soap Bubbles", "Jean Siméon Chardin", "probably 1733/1734", "oil on canvas", "overall: 93 x 74.6 cm (36 5/8 x 29 3/8 in.)  framed: 116.2 x 97.8 x 11.4 cm (45 3/4 x 38 1/2 x 4 1/2 in.)"),
        Entry("41650", "209cd1af-4d16-442b-b196-ae7bcb3cca22", "The Kitchen Maid", "Jean Siméon Chardin", "1738", "oil on canvas", "overall: 46.2 x 37.5 cm (18 3/16 x 14 3/4 in.)  framed: 61.9 x 53.7 x 7.3 cm (24 3/8 x 21 1/8 x 2 7/8 in.)"),
        Entry("46149", "768878fe-0382-42fb-a74e-536be63690e7", "Ceres (Summer)", "Antoine Watteau", "c. 1717/1718", "oil on canvas", "overall (oval): 141.6 x 115.7 cm (55 3/4 x 45 9/16 in.)"),
        Entry("32687", "56de693a-9c4c-4777-aaa0-fc7052b836e1", "The Italian Comedians", "Antoine Watteau", "probably 1720", "oil on canvas", "overall: 63.8 × 76.2 cm (25 1/8 × 30 in.)  framed: 94.62 × 107 × 13.65 cm (37 1/4 × 42 1/8 × 5 3/8 in.)"),
        Entry("46184", "5f86ad9a-2691-4771-9e6a-4f2792c62eba", "Landscape", "Jacob van Ruisdael", "c. 1670", "oil on canvas", "overall: 53.2 x 60 cm (20 15/16 x 23 5/8 in.)  framed: 78.7 x 85.1 x 9.5 cm (31 x 33 1/2 x 3 3/4 in.)"),
        Entry("1219", "207a1259-910e-4519-87d6-f1ad23e6b209", "Forest Scene", "Jacob van Ruisdael", "c. 1655", "oil on canvas", "overall: 105.5 x 123.4 cm (41 9/16 x 48 9/16 in.)"),
        Entry("51095", "6f7521dc-a2a8-4c9f-8206-f3db66eccb86", "The Judgment of Paris", "Claude Lorrain", "1645/1646", "oil on canvas", "overall: 112.3 x 149.5 cm (44 3/16 x 58 7/8 in.)  framed: 143.5 x 182.3 x 8.6 cm (56 1/2 x 71 3/4 x 3 3/8 in.)"),
        Entry("41657", "e7c96521-c176-435a-a019-3b9f012742ce", "Landscape with Merchants", "Claude Lorrain", "c. 1629", "oil on canvas", "overall: 97.2 x 143.6 cm (38 1/4 x 56 9/16 in.)"),
        Entry("32692", "0ad4855e-760a-476f-bbbb-8164f430b4ec", "The Baptism of Christ", "Nicolas Poussin", "1641/1642", "oil on canvas", "overall: 95.5 x 121 cm (37 5/8 x 47 5/8 in.)  framed: 123.8 x 149.9 x 14 cm (48 3/4 x 59 x 5 1/2 in.)"),
        Entry("46470", "c77f8b64-98a2-4b3c-b270-1863ece147c5", "The Assumption of the Virgin", "Nicolas Poussin", "c. 1630/1632", "oil on canvas", "overall: 134.4 x 98.1 cm (52 15/16 x 38 5/8 in.)  framed: 171.8 x 135.3 x 13.7 cm (67 5/8 x 53 1/4 x 5 3/8 in.)"),
        Entry("46060", "3b398f2e-ba99-4455-b55f-824e39f849f5", "Bacchus and Ariadne", "Giovanni Battista Tiepolo", "c. 1743/1745", "oil on canvas", "overall: 214 × 232.4 cm (84 1/4 × 91 1/2 in.)"),
        Entry("41693", "28a2367a-927b-40a2-9c33-6f0d1ca932cc", "Apollo Pursuing Daphne", "Giovanni Battista Tiepolo", "c. 1755/1760", "oil on canvas", "overall: 68.5 x 87 cm (26 15/16 x 34 1/4 in.)  framed: 88.3 x 105.7 x 5.7 cm (34 3/4 x 41 5/8 x 2 1/4 in.)"),
        Entry("46152", "dc5b44e5-2145-4e4c-b700-28194dff91d7", "The Porta Portello, Padua", "Canaletto", "c. 1741/1742", "oil on canvas", "overall: 62 x 109 cm (24 7/16 x 42 15/16 in.)  framed: 123.8 x 77.5 x 5.4 cm (48 3/4 x 30 1/2 x 2 1/8 in.)"),
        Entry("32588", "c25be5bf-4592-4102-a908-17082b19542d", "The Square of Saint Mark's, Venice", "Canaletto", "1742/1744", "oil on canvas", "overall: 114.6 x 153 cm (45 1/8 x 60 1/4 in.)"),
        Entry("41590", "cb225bd2-9148-4095-886c-5a2687bcb9e8", "The Holy Family", "Giorgione", "probably c. 1500", "oil on panel transferred to hardboard", "overall: 37.3 x 45.6 cm (14 11/16 x 17 15/16 in.)  framed: 55.9 x 64.8 x 7.6 cm (22 x 25 1/2 x 3 in.)"),
        Entry("432", "77d22f22-777b-456f-adc6-baf1e010b832", "The Adoration of the Shepherds", "Giorgione", "1505/1510", "oil on panel", "overall: 90.8 x 110.5 cm (35 3/4 x 43 1/2 in.)"),
        Entry("48", "c4823e40-c213-4d32-a42b-56bd2330a6c5", "Madonna and Child with Angels", "Hans Memling", "after 1479", "oil on panel", "painted surface: 57.6 × 46.4 cm (22 11/16 × 18 1/4 in.)  overall (panel): 58.8 × 48 cm (23 1/8 × 18 7/8 in.)  framed: 69.22 × 57.47 × 9.53 cm (27 1/4 × 22 5/8 × 3 3/4 in.)"),
        Entry("49", "8835af10-db33-41e3-8684-4fc3117c2a15", "Portrait of a Man with an Arrow", "Hans Memling", "c. 1470/1475", "oil on panel", "painted surface: 31.3 x 25.1 cm (12 5/16 x 9 7/8 in.)  overall (panel): 31.9 x 25.8 cm (12 9/16 x 10 3/16 in.)  framed: 40.2 x 32.7 x 6.4 cm (15 13/16 x 12 7/8 x 2 1/2 in.)"),
        Entry("41600", "9931c64e-f49b-440b-9ca8-7eea19df3c1f", "Portrait of a Clergyman (Johann Dorsch?)", "Albrecht Dürer", "1516", "oil on parchment on fabric", "painted surface: 41.7 x 32.7 cm (16 7/16 x 12 7/8 in.)  support: 43 x 33 cm (16 15/16 x 13 in.)  framed: 60.5 x 51.3 x 4.4 cm (23 13/16 x 20 3/16 x 1 3/4 in.)"),
        Entry("41645", "03ee67ee-dd0e-443f-84ef-ede5f62ce0cd", "Death and the Miser", "Hieronymus Bosch", "c. 1485/1490", "oil on panel", "overall: 93 × 31 cm (36 5/8 × 12 3/16 in.)  framed: 107.95 × 46.04 × 9.53 cm (42 1/2 × 18 1/8 × 3 3/4 in.)"),
        Entry("56662", "c9129cd8-4893-443a-ac43-8a64fdab5852", "Baby (Cradle)", "Gustav Klimt", "1917/1918", "oil on canvas", "overall: 110.9 x 110.4 cm (43 11/16 x 43 7/16 in.)  framed: 116.21 x 115.89 x 6.67 cm (45 3/4 x 45 5/8 x 2 5/8 in.)"),
        Entry("69392", "6bea4e79-1320-4c0a-96b1-d5aa2f149dfe", "New York", "George Bellows", "1911", "oil on canvas", "overall: 106.7 x 152.4 cm (42 x 60 in.)  framed: 134.6 x 181.8 x 10.1 cm (53 x 71 9/16 x 4 in.)"),
        Entry("61353", "3f8ce7ab-561c-45b4-9ea6-ed1333a7af32", "My Family", "George Bellows", "1916", "oil on canvas", "overall: 151 x 167.8 cm (59 7/16 x 66 1/16 in.)  framed: 177.8 x 194 x 9.5 cm (70 x 76 3/8 x 3 3/4 in.)"),
        Entry("46631", "40d7c2c9-36f2-47d8-be55-889dc6f4e53c", "Nude Seated", "Childe Hassam", "1912", "oil on canvas", "overall: 61 x 55.9 cm (24 x 22 in.)  framed: 85.4 x 80.3 x 7.6 cm (33 5/8 x 31 5/8 x 3 in.)"),
        Entry("166494", "4848271f-e2ab-47e6-9055-cfab45b24b66", "The New York Window", "Childe Hassam", "1912", "oil on canvas", "overall: 116.5 × 89.1 cm (45 7/8 × 35 1/16 in.)  framed: 148.6 × 121.6 × 8.3 cm (58 1/2 × 47 7/8 × 3 1/4 in.)"),
        Entry("46648", "b87b09a9-bc5c-4c95-8010-69c7c2abcd05", "Léon Bakst", "Amedeo Modigliani", "1917", "oil on canvas", "overall: 55.3 x 33 cm (21 3/4 x 13 in.)  framed: 78.1 x 55.9 x 3.8 cm (30 3/4 x 22 x 1 1/2 in.)"),
        Entry("46519", "ad117357-25b4-4058-b01a-7ea0db281ea0", "Café Singer", "Amedeo Modigliani", "1917", "oil on canvas", "overall: 92.4 x 60.3 cm (36 3/8 x 23 3/4 in.)  framed: 112.4 x 80.3 cm (44 1/4 x 31 5/8 in.)"),
        Entry("47184", "b0aa3afc-ad2c-46e3-8cc4-fe4b2d6e644e", "Sunset", "Winslow Homer", "c. 1875", "oil on canvas", "overall: 39.4 x 57.2 cm (15 1/2 x 22 1/2 in.)  framed: 57.2 x 74.9 cm (22 1/2 x 29 1/2 in.)"),
        Entry("66420", "3d26f129-aa76-4f97-b64d-bc0d4157207c", "Autumn", "Winslow Homer", "1877", "oil on canvas", "overall: 97.1 x 58.9 cm (38 1/4 x 23 3/16 in.)  framed: 126.4 x 91.1 x 7.9 cm (49 3/4 x 35 7/8 x 3 1/8 in.)"),
        Entry("43673", "c2dca112-8970-4ad5-a96c-e15152e19291", "Louis Husson", "Thomas Eakins", "1899", "oil on canvas", "overall: 61 x 50.9 cm (24 x 20 1/16 in.)  framed: 76.2 x 66 x 6.7 cm (30 x 26 x 2 5/8 in.)"),
        Entry("61251", "81fe0da8-b374-4749-90f1-d39b9c3d80b6", "Baby at Play", "Thomas Eakins", "1876", "oil on canvas", "overall: 81.9 x 122.8 cm (32 1/4 x 48 3/8 in.)  framed: 106.7 x 147.3 cm (42 x 58 in.)"),
        Entry("166471", "482e9978-5e15-4947-bf8b-67275347b13d", "Simplon Pass", "John Singer Sargent", "1911", "oil on canvas", "overall: 71.8 × 92.6 cm (28 1/4 × 36 7/16 in.)  framed: 92.1 × 112.7 × 8.9 cm (36 1/4 × 44 3/8 × 3 1/2 in.)"),
        Entry("129288", "174d294f-d2bd-4319-aada-9f217f2541ed", "Pavement, Cairo", "John Singer Sargent", "1891", "oil on canvas", "overall: 48.3 x 58.4 cm (19 x 23 in.)  framed: 68.6 x 78.7 x 7 cm (27 x 31 x 2 3/4 in.)"),
        Entry("61254", "6ca3d2cf-0738-4644-9b72-2c5fea4eeeb0", "Wapping", "James McNeill Whistler", "1860-1864", "oil on canvas", "overall: 72 x 101.8 cm (28 3/8 x 40 1/16 in.)  framed: 92.1 x 123.5 x 7.6 cm (36 1/4 x 48 5/8 x 3 in.)"),
        Entry("35081", "a7d7601a-e81e-4eb1-bc2c-e3295c0946ca", "Alice Butt", "James McNeill Whistler", "c. 1895", "oil on canvas", "overall: 51.7 x 38.1 cm (20 3/8 x 15 in.)  framed: 86.4 x 73 x 8.9 cm (34 x 28 3/4 x 3 1/2 in.)"),
        Entry("116", "d90b641f-b6fe-4fc4-a520-69accf46513b", "Mortlake Terrace", "Joseph Mallord William Turner", "1827", "oil on canvas", "overall: 92.1 x 122.2 cm (36 1/4 x 48 1/8 in.)  framed: 111.1 x 143.2 x 9.5 cm (43 3/4 x 56 3/8 x 3 3/4 in.)"),
        Entry("117", "4f117b4f-4efe-4b2e-88e7-a01975003d95", "Approach to Venice", "Joseph Mallord William Turner", "1844", "oil on canvas", "overall: 62 x 94 cm (24 7/16 x 37 in.)  framed: 88 x 118.4 x 12.4 cm (34 5/8 x 46 5/8 x 4 7/8 in.)"),
        Entry("93667", "b5e701e6-b6f3-4622-9e2a-9bca9559bcc3", "Yarmouth Jetty", "John Constable", "1822", "oil on canvas", "overall: 31.7 × 50.8 cm (12 1/2 × 20 in.)"),
        Entry("1146", "f43020bc-c6cb-4225-9808-f95d854f5025", "The White Horse", "John Constable", "1818-1819", "oil on canvas", "overall: 127 x 183 cm (50 x 72 1/16 in.)  framed: 164.5 x 219.7 x 17.2 cm (64 3/4 x 86 1/2 x 6 3/4 in.)"),
    )
}
