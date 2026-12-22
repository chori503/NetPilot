package com.chori503.netpilot.domain.identification

/**
 * Heuristics derived from common default hostnames and vendors' product lines. They are hints,
 * kept as data so they can be extended and tested without touching the matching logic.
 */
internal data class HostnameRule(
    val pattern: Regex,
    val type: DeviceType,
    val brand: String?,
    /** Fixed model name, or null to use the regex group named `model` when present. */
    val model: String? = null,
)

internal data class VendorRule(
    val keyword: String,
    val brand: String?,
    val type: DeviceType = DeviceType.UNKNOWN,
    val confidence: Confidence = Confidence.MEDIUM,
)

private fun rx(pattern: String) = Regex(pattern, RegexOption.IGNORE_CASE)

/** Model variant suffixes commonly written as a separate hostname segment ("Galaxy-S23-Ultra"). */
private const val VARIANT = "(?:[-_ ](?:ultra|plus|pro|max|lite|fe|mini))*"

/** Ordered: the first match wins, so specific rules come before generic ones. */
internal val HOSTNAME_RULES = listOf(
    HostnameRule(rx("ipad"), DeviceType.TABLET, "Apple", model = "iPad"),
    HostnameRule(rx("iphone"), DeviceType.PHONE, "Apple", model = "iPhone"),
    HostnameRule(rx("apple[-_ ]?watch"), DeviceType.WEARABLE, "Apple", model = "Apple Watch"),
    HostnameRule(rx("apple[-_ ]?tv"), DeviceType.STREAMING_DEVICE, "Apple", model = "Apple TV"),
    HostnameRule(rx("(?<model>macbook([-_ ]?(air|pro))?|imac|mac[-_ ]?mini|mac[-_ ]?studio)"), DeviceType.COMPUTER, "Apple"),
    HostnameRule(rx("(?<model>galaxy[-_ ]?tab[-_ ]?\\w*)"), DeviceType.TABLET, "Samsung"),
    HostnameRule(rx("(?<model>galaxy[-_ ]?watch\\w*)"), DeviceType.WEARABLE, "Samsung"),
    HostnameRule(rx("(?<model>galaxy[-_ ]?(s|a|m|z|note)[-_ ]?\\w*$VARIANT)"), DeviceType.PHONE, "Samsung"),
    HostnameRule(rx("(?<model>pixel[-_ ]?\\d+\\w*$VARIANT)"), DeviceType.PHONE, "Google"),
    HostnameRule(rx("(?<model>(?:redmi|poco)[-_ ]?\\w*$VARIANT)"), DeviceType.PHONE, "Xiaomi"),
    HostnameRule(rx("nintendo[-_ ]?switch"), DeviceType.GAME_CONSOLE, "Nintendo", model = "Switch"),
    HostnameRule(rx("nintendo"), DeviceType.GAME_CONSOLE, "Nintendo"),
    HostnameRule(rx("\\b(?<model>ps[345])\\b|playstation"), DeviceType.GAME_CONSOLE, "Sony"),
    HostnameRule(rx("xbox"), DeviceType.GAME_CONSOLE, "Microsoft", model = "Xbox"),
    HostnameRule(rx("steam[-_ ]?deck"), DeviceType.GAME_CONSOLE, "Valve", model = "Steam Deck"),
    HostnameRule(rx("chromecast"), DeviceType.STREAMING_DEVICE, "Google", model = "Chromecast"),
    HostnameRule(rx("fire[-_ ]?tv"), DeviceType.STREAMING_DEVICE, "Amazon", model = "Fire TV"),
    HostnameRule(rx("roku"), DeviceType.STREAMING_DEVICE, "Roku"),
    HostnameRule(rx("echo[-_ ]?(dot|show)|alexa"), DeviceType.SMART_SPEAKER, "Amazon", model = "Echo"),
    HostnameRule(rx("google[-_ ]?home|nest[-_ ]?(mini|audio|hub)"), DeviceType.SMART_SPEAKER, "Google"),
    HostnameRule(rx("sonos"), DeviceType.SMART_SPEAKER, "Sonos"),
    HostnameRule(rx("bravia"), DeviceType.TV, "Sony", model = "Bravia"),
    HostnameRule(rx("webos|lgwebostv"), DeviceType.TV, "LG"),
    HostnameRule(rx("tizen|samsung[-_ ]?tv"), DeviceType.TV, "Samsung"),
    HostnameRule(rx("android[-_ ]?tv|smart[-_ ]?tv|\\btv\\b"), DeviceType.TV, null),
    HostnameRule(rx("watch"), DeviceType.WEARABLE, null),
    HostnameRule(rx("printer|^brn[0-9a-f]{6,}|^hp[0-9a-f]{6}\\b|^epson|^canon"), DeviceType.PRINTER, null),
    HostnameRule(rx("camera|\\bcam\\b|ipcam|\\bnvr\\b|\\bdvr\\b"), DeviceType.CAMERA, null),
    HostnameRule(rx("^esp[-_]|tasmota|shelly|tuya|smart[-_ ]?plug|\\bbulb\\b"), DeviceType.SMART_HOME, null),
    HostnameRule(rx("^desktop-|^laptop-|thinkpad|-pc$|\\bpc\\b"), DeviceType.COMPUTER, null),
    // Android's default DHCP hostname ("android-1a2b3c...").
    HostnameRule(rx("^android[-_][0-9a-f]+"), DeviceType.PHONE, null),
)

/** Matched as substrings of the lower-cased registry name; first match wins. */
internal val VENDOR_RULES = listOf(
    VendorRule("nintendo", "Nintendo", DeviceType.GAME_CONSOLE, Confidence.HIGH),
    VendorRule("sony interactive", "Sony PlayStation", DeviceType.GAME_CONSOLE, Confidence.HIGH),
    VendorRule("roku", "Roku", DeviceType.STREAMING_DEVICE, Confidence.HIGH),
    VendorRule("sonos", "Sonos", DeviceType.SMART_SPEAKER, Confidence.HIGH),
    VendorRule("hikvision", "Hikvision", DeviceType.CAMERA, Confidence.HIGH),
    VendorRule("dahua", "Dahua", DeviceType.CAMERA, Confidence.HIGH),
    VendorRule("ezviz", "EZVIZ", DeviceType.CAMERA, Confidence.HIGH),
    VendorRule("seiko epson", "Epson", DeviceType.PRINTER, Confidence.MEDIUM),
    VendorRule("brother industries", "Brother", DeviceType.PRINTER, Confidence.MEDIUM),
    VendorRule("espressif", null, DeviceType.SMART_HOME, Confidence.MEDIUM),
    VendorRule("tuya", "Tuya", DeviceType.SMART_HOME, Confidence.MEDIUM),
    VendorRule("raspberry pi", "Raspberry Pi", DeviceType.COMPUTER, Confidence.MEDIUM),
    VendorRule("fitbit", "Fitbit", DeviceType.WEARABLE, Confidence.MEDIUM),
    VendorRule("garmin", "Garmin", DeviceType.WEARABLE, Confidence.MEDIUM),
    VendorRule("motorola mobility", "Motorola", DeviceType.PHONE, Confidence.MEDIUM),
    VendorRule("oneplus", "OnePlus", DeviceType.PHONE, Confidence.MEDIUM),
    VendorRule("guangdong oppo", "OPPO", DeviceType.PHONE, Confidence.MEDIUM),
    VendorRule("vivo mobile", "vivo", DeviceType.PHONE, Confidence.MEDIUM),
    VendorRule("realme", "realme", DeviceType.PHONE, Confidence.MEDIUM),
    VendorRule("tp-link", "TP-Link", DeviceType.NETWORK_EQUIPMENT, Confidence.LOW),
    VendorRule("ubiquiti", "Ubiquiti", DeviceType.NETWORK_EQUIPMENT, Confidence.MEDIUM),
    VendorRule("netgear", "Netgear", DeviceType.NETWORK_EQUIPMENT, Confidence.LOW),
    // Wi-Fi chip makers: the device is most likely a computer, but the brand is unknown.
    VendorRule("intel corporate", null, DeviceType.COMPUTER, Confidence.LOW),
    VendorRule("azurewave", null, DeviceType.COMPUTER, Confidence.LOW),
    VendorRule("liteon", null, DeviceType.COMPUTER, Confidence.LOW),
    // Multi-category brands: brand is known, type needs the hostname.
    VendorRule("apple", "Apple"),
    VendorRule("samsung", "Samsung"),
    VendorRule("xiaomi", "Xiaomi"),
    VendorRule("huawei", "Huawei"),
    VendorRule("honor device", "Honor"),
    VendorRule("google", "Google"),
    VendorRule("amazon", "Amazon"),
    VendorRule("lg electronics", "LG"),
    VendorRule("sony", "Sony"),
    VendorRule("microsoft", "Microsoft"),
    VendorRule("dell", "Dell"),
    VendorRule("lenovo", "Lenovo"),
    VendorRule("hewlett packard", "HP"),
    VendorRule("hp inc", "HP"),
    VendorRule("tcl", "TCL"),
    VendorRule("hisense", "Hisense"),
)
