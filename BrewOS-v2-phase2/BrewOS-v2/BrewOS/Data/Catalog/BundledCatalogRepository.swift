import Foundation
import BrewCore

/// Format du fichier `catalog.json` (voir docs/CATALOG_FORMAT.md).
struct CatalogDocument: Decodable {
    struct SourceRecord: Decodable {
        var title: String
        var reference: String?
        var url: String?
        var verifiedOn: String?
        var reliability: Reliability
    }

    var schemaVersion: Int
    var catalogVersion: String
    var sources: [String: SourceRecord]
    var malts: [MaltEntry]
    var hops: [HopEntry]
    var yeasts: [YeastEntry]
    var additives: [AdditiveEntry]
    var waterProfiles: [WaterProfileEntry]
    var styles: [BeerStyle]
}

/// Charge le catalogue embarqué dans l'application, le valide et refuse tout catalogue incohérent.
struct BundledCatalogRepository: CatalogRepository {
    static let supportedSchemaVersion = 1

    private final class BundleToken {}

    let bundle: Bundle
    let resourceName: String

    init(bundle: Bundle? = nil, resourceName: String = "catalog") {
        self.bundle = bundle ?? Bundle(for: BundleToken.self)
        self.resourceName = resourceName
    }

    func loadCatalog() throws -> Catalog {
        guard let url = bundle.url(forResource: resourceName, withExtension: "json") else {
            throw CatalogError.resourceMissing("\(resourceName).json")
        }
        return try Self.makeCatalog(from: Data(contentsOf: url))
    }

    static func makeCatalog(from data: Data) throws -> Catalog {
        let document: CatalogDocument
        do {
            document = try JSONDecoder().decode(CatalogDocument.self, from: data)
        } catch {
            throw CatalogError.decoding(String(describing: error))
        }
        guard document.schemaVersion == supportedSchemaVersion else {
            throw CatalogError.validation(["Version de schéma non prise en charge : \(document.schemaVersion)."])
        }

        var sources: [String: DataSource] = [:]
        var problems: [String] = []
        for (id, record) in document.sources {
            var verified: Date?
            if let text = record.verifiedOn {
                verified = parseDay(text)
                if verified == nil { problems.append("Source \(id) : date de vérification illisible (\(text)).") }
            }
            var url: URL?
            if let text = record.url {
                url = URL(string: text)
                if url == nil { problems.append("Source \(id) : URL illisible (\(text)).") }
            }
            sources[id] = DataSource(title: record.title, reference: record.reference, url: url,
                                     verifiedOn: verified, reliability: record.reliability)
        }

        let catalog = Catalog(catalogVersion: document.catalogVersion, sources: sources,
                              malts: document.malts, hops: document.hops, yeasts: document.yeasts,
                              additives: document.additives, waterProfiles: document.waterProfiles,
                              styles: document.styles)
        problems += CatalogValidator.problems(in: catalog)
        guard problems.isEmpty else { throw CatalogError.validation(problems) }
        return catalog
    }

    /// Date « AAAA-MM-JJ » interprétée en UTC.
    private static func parseDay(_ text: String) -> Date? {
        let formatter = DateFormatter()
        formatter.locale = Locale(identifier: "en_US_POSIX")
        formatter.timeZone = TimeZone(identifier: "UTC")
        formatter.dateFormat = "yyyy-MM-dd"
        return formatter.date(from: text)
    }
}
