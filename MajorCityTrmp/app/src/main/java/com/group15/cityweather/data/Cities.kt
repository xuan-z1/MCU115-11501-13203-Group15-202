package com.group15.cityweather.data

/** 20 個縣市，依 北 → 中 → 南 → 東 → 離島 排序 */
object Cities {
    val all: List<City> = listOf(
        City("taipei", "臺北市", "Taipei City", "臺北市", 25.0330, 121.5654, Region.NORTH),
        City("newtaipei", "新北市", "New Taipei City", "板橋", 25.0143, 121.4672, Region.NORTH),
        City("keelung", "基隆市", "Keelung City", "基隆", 25.1276, 121.7392, Region.NORTH),
        City("taoyuan", "桃園市", "Taoyuan City", "桃園", 24.9936, 121.3010, Region.NORTH),
        City("hsinchu", "新竹市", "Hsinchu City", "新竹", 24.8039, 120.9647, Region.NORTH),
        City("miaoli", "苗栗縣", "Miaoli County", "苗栗市", 24.5602, 120.8214, Region.CENTRAL),
        City("taichung", "臺中市", "Taichung City", "臺中", 24.1477, 120.6736, Region.CENTRAL),
        City("changhua", "彰化縣", "Changhua County", "彰化市", 24.0809, 120.5385, Region.CENTRAL),
        City("nantou", "南投縣", "Nantou County", "南投市", 23.9097, 120.6838, Region.CENTRAL),
        City("yunlin", "雲林縣", "Yunlin County", "斗六市", 23.7092, 120.5434, Region.CENTRAL),
        City("chiayi", "嘉義市", "Chiayi City", "嘉義", 23.4801, 120.4491, Region.SOUTH),
        City("tainan", "臺南市", "Tainan City", "臺南", 22.9999, 120.2270, Region.SOUTH),
        City("kaohsiung", "高雄市", "Kaohsiung City", "高雄", 22.6273, 120.3014, Region.SOUTH),
        City("pingtung", "屏東縣", "Pingtung County", "屏東市", 22.6690, 120.4862, Region.SOUTH),
        City("yilan", "宜蘭縣", "Yilan County", "宜蘭市", 24.7570, 121.7533, Region.EAST),
        City("hualien", "花蓮縣", "Hualien County", "花蓮市", 23.9871, 121.6015, Region.EAST),
        City("taitung", "臺東縣", "Taitung County", "臺東市", 22.7583, 121.1444, Region.EAST),
        City("penghu", "澎湖縣", "Penghu County", "馬公市", 23.5655, 119.5793, Region.ISLAND),
        City("kinmen", "金門縣", "Kinmen County", "金城鎮", 24.4366, 118.3186, Region.ISLAND),
        City("lienchiang", "連江縣", "Lienchiang County", "南竿", 26.1597, 119.9496, Region.ISLAND)
    )

    fun byId(id: String?): City? = all.firstOrNull { it.id == id }
}
