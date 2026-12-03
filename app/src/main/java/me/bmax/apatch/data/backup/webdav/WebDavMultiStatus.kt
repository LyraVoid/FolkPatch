package me.bmax.apatch.data.backup.webdav

import java.io.InputStream
import java.net.URLDecoder
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

data class WebDavResource(
    val href: String,
    val isCollection: Boolean,
    val contentLength: Long,
    val lastModifiedEpochMs: Long?,
)

object WebDavMultiStatus {

    private val HTTP_DATE: DateTimeFormatter = DateTimeFormatter.RFC_1123_DATE_TIME

    fun parse(xml: InputStream): List<WebDavResource> {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
            isExpandEntityReferences = false
            runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
            runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
            runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
        }
        val document = factory.newDocumentBuilder().parse(xml)
        val responses = document.getElementsByTagNameNS("*", "response")
        val resources = ArrayList<WebDavResource>(responses.length)
        for (index in 0 until responses.length) {
            val response = responses.item(index) as? Element ?: continue
            val href = response.childText("href") ?: continue
            val prop = response.successfulProp() ?: continue
            resources += WebDavResource(
                href = href,
                isCollection = prop.firstChildElement("resourcetype")
                    ?.hasChildElement("collection") == true,
                contentLength = prop.childText("getcontentlength")?.toLongOrNull() ?: 0L,
                lastModifiedEpochMs = prop.childText("getlastmodified")?.let(::parseHttpDate),
            )
        }
        return resources
    }

    private fun Element.successfulProp(): Element? {
        val propstats = childElements("propstat")
        propstats.firstOrNull { it.statusCode() == 200 }
            ?.let { return it.firstChildElement("prop") }
        if (propstats.none { it.firstChildElement("status") != null }) {
            return propstats.firstOrNull()?.firstChildElement("prop")
        }
        return null
    }

    private fun Element.statusCode(): Int? =
        childText("status")?.split(' ')?.firstNotNullOfOrNull { it.toIntOrNull() }

    private fun parseHttpDate(value: String): Long? =
        runCatching { ZonedDateTime.parse(value, HTTP_DATE).toInstant().toEpochMilli() }.getOrNull()

    private fun Element.childElements(localName: String): List<Element> {
        val result = ArrayList<Element>()
        val nodes = childNodes
        for (index in 0 until nodes.length) {
            val node = nodes.item(index)
            if (node is Element && node.localName == localName) result += node
        }
        return result
    }

    private fun Element.firstChildElement(localName: String): Element? =
        childElements(localName).firstOrNull()

    private fun Element.hasChildElement(localName: String): Boolean =
        firstChildElement(localName) != null

    private fun Element.childText(localName: String): String? =
        firstChildElement(localName)?.textContent?.takeIf { it.isNotBlank() }
}

object WebDavHref {

    fun toPath(href: String): String {
        val withoutQuery = href.substringBefore('#').substringBefore('?')
        val path = if ("://" in withoutQuery) {
            "/" + withoutQuery.substringAfter("://").substringAfter('/', "")
        } else {
            withoutQuery
        }
        return percentDecode(path.ifEmpty { "/" })
    }

    fun relativize(basePath: String, href: String): String? {
        val base = "/" + basePath.trim('/')
        val path = toPath(href)
        if (path == base) return ""
        val prefix = if (base == "/") "/" else "$base/"
        if (!path.startsWith(prefix)) return null
        return path.removePrefix(prefix)
    }

    private fun percentDecode(value: String): String =
        runCatching { URLDecoder.decode(value.replace("+", "%2B"), "UTF-8") }.getOrDefault(value)
}
