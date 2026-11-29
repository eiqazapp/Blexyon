package com.example.localization

import com.example.model.RadarCategory
import com.example.model.RadarTemplateItem

object BlexyonTemplates {
    fun forLanguage(lang: AppLanguage): List<RadarTemplateItem> = when (lang) {
        AppLanguage.AR -> templatesAr
        AppLanguage.EN -> templatesEn
        AppLanguage.FR -> templatesFr
        AppLanguage.ES -> templatesEs
        AppLanguage.PT -> templatesPt
        AppLanguage.DE -> templatesDe
        AppLanguage.IT -> templatesIt
    }

    private val templatesAr = listOf(
        RadarTemplateItem(
            id = "deal_macbook",
            category = RadarCategory.DEALS,
            title = "هبوط أسعار الأجهزة التقنية",
            description = "رصد تخفيضات اللابتوب أو الهواتف الرائدة تحت حد سعري معين من متاجر موثوقة.",
            prompt = "نبّهني عند هبوط سعر MacBook Pro M4 أو MacBook Air M4 تحت 1400 دولار في متجر رسمي",
            includeCriteria = "متجر رسمي أو موزع معتمد، جديد، شحن متاح",
            excludeCriteria = "مستعمل، مجدد، إكسسوارات، مقالات مقارنة"
        ),
        RadarTemplateItem(
            id = "deal_flights",
            category = RadarCategory.DEALS,
            title = "عروض تذاكر الطيران المفاجئة",
            description = "التقاط تخفيضات شركات الطيران المباشرة لوجهاتك المفضلة.",
            prompt = "راقب عروض تذاكر الطيران المخفضة بنسبة 40% فأكثر على الرحلات الدولية المباشرة",
            includeCriteria = "حجز مباشر من شركة الطيران، خصم حقيقي، تاريخ محدد",
            excludeCriteria = "وكالات غير موثوقة، تذاكر منتهية"
        ),
        RadarTemplateItem(
            id = "job_remote_kotlin",
            category = RadarCategory.JOBS,
            title = "وظائف أندرويد وKotlin عن بُعد",
            description = "فرص عمل عالمية عن بُعد براتب معلن بدون تكرار الوسطاء.",
            prompt = "ارصد وظائف Senior Android Engineer أو Kotlin Compose عن بُعد بالكامل براتب واضح",
            includeCriteria = "عمل عن بُعد بالكامل، نطاق الراتب مذكور، توظيف مباشر",
            excludeCriteria = "محتوى تسويقي، وظائف منتهية، تدريب غير مدفوع"
        ),
        RadarTemplateItem(
            id = "job_scholarships",
            category = RadarCategory.JOBS,
            title = "منح دراسية ممولة بالكامل",
            description = "فتح باب التقديم للمنح الدولية والزمالات البحثية قبل إغلاقها.",
            prompt = "نبّهني فور إعلان منح ماجستير أو دكتوراه ممولة بالكامل في أوروبا أو أمريكا مع الموعد النهائي",
            includeCriteria = "تمويل كامل، موعد التقديم مفتوح، جامعة أو مؤسسة رسمية",
            excludeCriteria = "ملخصات قديمة، مقالات إرشادية عامة"
        ),
        RadarTemplateItem(
            id = "tech_gemini_releases",
            category = RadarCategory.TECH,
            title = "إطلاقات نماذج الذكاء الاصطناعي",
            description = "رصد الإعلانات الرسمية للنماذج الجديدة وواجهات API وتحديثات الأسعار.",
            prompt = "راقب الإعلانات الرسمية عن إطلاق نماذج Gemini أو أدوات المطورين مع تفاصيل التسعير والحدود",
            includeCriteria = "إعلان رسمي، ورقة بحثية، أو توثيق مطورين",
            excludeCriteria = "شائعات، إعادة تغريد، فيديوهات سطحية"
        ),
        RadarTemplateItem(
            id = "tech_zero_day",
            category = RadarCategory.TECH,
            title = "تنبيهات الثغرات الحرجة",
            description = "متابعة الثغرات الأمنية عالية الخطورة وإصلاحاتها الفورية.",
            prompt = "ارصد تنبيهات الثغرات الحرجة CVE مع توفر تصحيح أمني رسمي في السحابة والأندرويد",
            includeCriteria = "رقم CVE، درجة الخطورة عالية، رابط التحديث الرسمي",
            excludeCriteria = "تكهنات غير مؤكدة"
        ),
        RadarTemplateItem(
            id = "fin_earnings",
            category = RadarCategory.FINANCE,
            title = "نتائج الأرباح والتوجيه المالي",
            description = "ملخص فوري لنتائج الشركات وتعديلات التوقعات الفصلية.",
            prompt = "نبّهني عند صدور نتائج أرباح شركات التكنولوجيا الكبرى مع مقارنة الإيرادات بالتوقعات",
            includeCriteria = "بيان أرباح رسمي، أرقام الإيرادات والربحية",
            excludeCriteria = "تحليلات رأي قبل الإعلان"
        ),
        RadarTemplateItem(
            id = "fin_rate_decisions",
            category = RadarCategory.FINANCE,
            title = "قرارات البنوك المركزية",
            description = "رصد قرارات الفائدة وبيانات التضخم فور صدورها.",
            prompt = "راقب قرارات أسعار الفائدة الصادرة عن الفيدرالي والبنك المركزي الأوروبي وتأثيرها الفوري",
            includeCriteria = "بيان رسمي للبنك المركزي، نسبة الفائدة الجديدة",
            excludeCriteria = "توقعات سابقة للقرار"
        ),
        RadarTemplateItem(
            id = "sports_transfers",
            category = RadarCategory.SPORTS,
            title = "صفقات الانتقال الرسمية",
            description = "تصفية شائعات الميركاتو والتركيز على الإعلانات الرسمية فقط.",
            prompt = "نبّهني فقط عند الإعلان الرسمي عن انتقالات اللاعبين الكبرى مع قيمة الصفقة ومدة العقد",
            includeCriteria = "بيان رسمي من النادي، توقيع مؤكد",
            excludeCriteria = "شائعات، مصادر مجهولة، احتمالات"
        ),
        RadarTemplateItem(
            id = "sports_tickets",
            category = RadarCategory.SPORTS,
            title = "طرح تذاكر البطولات الكبرى",
            description = "إشارة مبكرة فور فتح بيع التذاكر الرسمي.",
            prompt = "ارصد فتح بيع تذاكر نهائيات البطولات القارية والعالمية من المنصة الرسمية",
            includeCriteria = "بيع رسمي مفتوح، رابط الشراء",
            excludeCriteria = "سوق سوداء، إعادة بيع بأسعار مضاعفة"
        ),
        RadarTemplateItem(
            id = "comp_pricing",
            category = RadarCategory.COMPETITORS,
            title = "تغييرات تسعير المنافسين",
            description = "رصد أي تعديل في خطط الأسعار أو إطلاق ميزة رئيسية لدى المنافسين.",
            prompt = "راقب تغييرات صفحة الأسعار أو إطلاق الباقات الجديدة لدى منافسي SaaS والذكاء الاصطناعي",
            includeCriteria = "تغيير سعر أو باقة، إعلان ميزة جديدة",
            excludeCriteria = "مقالات مدونة عامة"
        ),
        RadarTemplateItem(
            id = "comp_brand_mentions",
            category = RadarCategory.COMPETITORS,
            title = "ذكر العلامة التجارية والمراجعات",
            description = "متابعة الإشارات المؤثرة والمراجعات التقنية الدقيقة.",
            prompt = "ارصد المراجعات العميقة والمقارنات المنشورة عن علامتنا التجارية عبر المنصات التقنية",
            includeCriteria = "مراجعة حقيقية أو دراسة حالة",
            excludeCriteria = "إعلانات مدفوعة، قوائم آلية"
        )
    )

    private val templatesEn = listOf(
        RadarTemplateItem("deal_macbook", RadarCategory.DEALS, "Flagship Tech Price Drops", "Track laptop or flagship hardware drops below your target price at verified stores.", "Alert me when MacBook Pro M4 drops under $1400 at an official store", "Official retailer or authorized dealer, brand new, in stock", "Used, refurbished, cases, affiliate blogs"),
        RadarTemplateItem("deal_flights", RadarCategory.DEALS, "Flash International Flight Deals", "Catch sudden direct-flight discounts of 40%+ from airline releases.", "Monitor direct international flight fare drops of 40% or more", "Official airline booking, verified discount", "Expired deals, spam aggregators"),
        RadarTemplateItem("job_remote_kotlin", RadarCategory.JOBS, "Remote Kotlin & Android Roles", "Global remote engineering roles with disclosed compensation.", "Track fully remote Senior Android Kotlin Compose jobs with salary disclosed", "Fully remote, salary range listed, direct company hiring", "Recruiter spam, unpaid internships"),
        RadarTemplateItem("job_scholarships", RadarCategory.JOBS, "Fully Funded Scholarships", "Early alerts when international fellowships and university grants open.", "Alert me when fully funded Masters or PhD scholarships open with deadlines", "Full funding, open application window, official university", "Old guides, expired cohorts"),
        RadarTemplateItem("tech_gemini_releases", RadarCategory.TECH, "AI Model & API Launches", "Monitor official model releases, benchmarks, and pricing updates.", "Track official Gemini and frontier AI model releases with API pricing details", "Official announcement, paper, or developer docs", "Unverified rumors, clickbait"),
        RadarTemplateItem("tech_zero_day", RadarCategory.TECH, "Critical CVE Security Advisories", "Stay ahead of high-severity vulnerabilities and vendor patches.", "Monitor critical CVE advisories with official patch links for Android and cloud", "CVE ID, high/critical severity, official patch URL", "Speculation without advisory"),
        RadarTemplateItem("fin_earnings", RadarCategory.FINANCE, "Tech Earnings & Guidance", "Instant 2-line briefs on revenue beats, misses, and guidance shifts.", "Alert me when major tech companies publish quarterly earnings vs consensus", "Official earnings release, revenue and EPS figures", "Pre-earnings opinion pieces"),
        RadarTemplateItem("fin_rate_decisions", RadarCategory.FINANCE, "Central Bank Rate Decisions", "Capture rate changes and inflation releases the moment they drop.", "Monitor Fed and ECB interest rate decisions and official policy statements", "Official central bank release, exact basis-point change", "Pre-meeting speculation"),
        RadarTemplateItem("sports_transfers", RadarCategory.SPORTS, "Confirmed Club Transfers", "Zero rumor mill—only official club-confirmed signings and fees.", "Alert me only on official football transfer announcements with fee and contract length", "Official club confirmation, signed deal", "Transfer rumors, gossip columns"),
        RadarTemplateItem("sports_tickets", RadarCategory.SPORTS, "Major Tournament Ticket Drops", "Early signal when official box-office ticket windows open.", "Monitor official ticket release windows for major international finals", "Official box office open, direct purchase link", "Scalper resale sites"),
        RadarTemplateItem("comp_pricing", RadarCategory.COMPETITORS, "Competitor Pricing & Plan Shifts", "Detect SaaS pricing tier updates and major product launches.", "Monitor competitor pricing page updates and new subscription tier launches", "Price change, new plan, official changelog", "Generic SEO blog posts"),
        RadarTemplateItem("comp_brand_mentions", RadarCategory.COMPETITORS, "Deep Brand Reviews & Comparisons", "Catch substantive product reviews and benchmark comparisons.", "Track in-depth technical reviews and comparisons mentioning our brand", "Substantive review or case study", "Auto-generated directory spam")
    )

    private val templatesFr = listOf(
        RadarTemplateItem(
            id = "deal_macbook",
            category = RadarCategory.DEALS,
            title = "Baisses de prix Tech",
            description = "Surveiller les baisses de prix sur le matériel phare en boutique officielle.",
            prompt = "Alerte-moi si le MacBook Pro M4 ou MacBook Air M4 passe sous 1400 € chez un revendeur officiel",
            includeCriteria = "Boutique officielle ou revendeur agréé, neuf, en stock",
            excludeCriteria = "Occasion, reconditionné, accessoires, blogs affiliés"
        ),
        RadarTemplateItem(
            id = "deal_flights",
            category = RadarCategory.DEALS,
            title = "Billets d'avion promo",
            description = "Capter les réductions de 40%+ sur les vols directs internationaux.",
            prompt = "Surveille les baisses de tarifs de 40 % ou plus sur les vols directs internationaux",
            includeCriteria = "Réservation directe compagnie aérienne, remise vérifiée",
            excludeCriteria = "Offres expirées, agrégateurs douteux"
        ),
        RadarTemplateItem(
            id = "job_remote_kotlin",
            category = RadarCategory.JOBS,
            title = "Emplois Kotlin à distance",
            description = "Postes Android Kotlin en télétravail avec salaire affiché.",
            prompt = "Suis les offres Senior Android Kotlin Compose 100 % en télétravail avec fourchette salariale",
            includeCriteria = "Télétravail complet, salaire indiqué, recrutement direct",
            excludeCriteria = "Spam recruteurs, stages non rémunérés"
        ),
        RadarTemplateItem(
            id = "job_scholarships",
            category = RadarCategory.JOBS,
            title = "Bourses financées à 100%",
            description = "Alertes dès l'ouverture des bourses internationales et doctorats.",
            prompt = "Préviens-moi dès l'ouverture de bourses de Master ou Doctorat entièrement financées avec date limite",
            includeCriteria = "Financement complet, candidatures ouvertes, université officielle",
            excludeCriteria = "Anciens guides, appels clôturés"
        ),
        RadarTemplateItem(
            id = "tech_gemini_releases",
            category = RadarCategory.TECH,
            title = "Sorties modèles IA & API",
            description = "Annonces officielles de modèles IA, tarifs et benchmarks.",
            prompt = "Surveille les annonces officielles de modèles Gemini et IA de pointe avec tarifs API",
            includeCriteria = "Annonce officielle, publication scientifique ou documentation développeur",
            excludeCriteria = "Rumeurs non vérifiées, pièges à clics"
        ),
        RadarTemplateItem(
            id = "tech_zero_day",
            category = RadarCategory.TECH,
            title = "Alertes failles critiques CVE",
            description = "Vulnérabilités critiques et correctifs officiels cloud/Android.",
            prompt = "Surveille les avis de failles critiques CVE avec lien de correctif officiel Android et cloud",
            includeCriteria = "Identifiant CVE, gravité élevée/critique, correctif officiel",
            excludeCriteria = "Spéculations sans avis officiel"
        ),
        RadarTemplateItem(
            id = "fin_earnings",
            category = RadarCategory.FINANCE,
            title = "Résultats financiers Tech",
            description = "Synthèse instantanée des revenus et prévisions trimestrielles.",
            prompt = "Alerte-moi à la publication des résultats trimestriels des géants Tech vs consensus",
            includeCriteria = "Communiqué financier officiel, chiffre d'affaires et BPA",
            excludeCriteria = "Articles d'opinion avant publication"
        ),
        RadarTemplateItem(
            id = "fin_rate_decisions",
            category = RadarCategory.FINANCE,
            title = "Décisions des banques centrales",
            description = "Taux directeurs Fed/BCE et communiqués officiels.",
            prompt = "Surveille les décisions de taux de la Fed et de la BCE et leurs communiqués officiels",
            includeCriteria = "Communiqué officiel de banque centrale, variation en points de base",
            excludeCriteria = "Prévisions avant réunion"
        ),
        RadarTemplateItem(
            id = "sports_transfers",
            category = RadarCategory.SPORTS,
            title = "Transferts officiels confirmés",
            description = "Uniquement les signatures officielles, zéro rumeur.",
            prompt = "Préviens-moi uniquement lors des transferts officiels confirmés avec montant et durée de contrat",
            includeCriteria = "Confirmation officielle du club, contrat signé",
            excludeCriteria = "Rumeurs de mercato, potins"
        ),
        RadarTemplateItem(
            id = "sports_tickets",
            category = RadarCategory.SPORTS,
            title = "Ouverture billetterie majeure",
            description = "Signal précoce dès l'ouverture des ventes officielles.",
            prompt = "Surveille l'ouverture officielle des billetteries pour les grandes finales internationales",
            includeCriteria = "Billetterie officielle ouverte, lien d'achat direct",
            excludeCriteria = "Sites de revente spéculatifs"
        ),
        RadarTemplateItem(
            id = "comp_pricing",
            category = RadarCategory.COMPETITORS,
            title = "Tarifs des concurrents",
            description = "Changements de prix et nouvelles offres SaaS concurrentes.",
            prompt = "Surveille les mises à jour tarifaires et nouveaux plans des concurrents SaaS et IA",
            includeCriteria = "Modification de prix, nouvelle offre, changelog officiel",
            excludeCriteria = "Articles de blog SEO génériques"
        ),
        RadarTemplateItem(
            id = "comp_brand_mentions",
            category = RadarCategory.COMPETITORS,
            title = "Mentions & tests de marque",
            description = "Tests approfondis et comparatifs techniques pertinents.",
            prompt = "Suis les tests techniques approfondis et comparatifs citant notre marque",
            includeCriteria = "Analyse de fond ou étude de cas",
            excludeCriteria = "Annuaires automatiques, contenu sponsorisé"
        )
    )

    private val templatesEs = listOf(
        RadarTemplateItem(
            id = "deal_macbook",
            category = RadarCategory.DEALS,
            title = "Bajadas de precio Tech",
            description = "Vigila portátiles y tecnología estrella bajo tu precio objetivo.",
            prompt = "Avísame cuando el MacBook Pro M4 baje de 1400 USD en una tienda oficial",
            includeCriteria = "Tienda oficial o distribuidor autorizado, nuevo, en stock",
            excludeCriteria = "Usado, reacondicionado, fundas, blogs de afiliados"
        ),
        RadarTemplateItem(
            id = "deal_flights",
            category = RadarCategory.DEALS,
            title = "Ofertas flash de vuelos",
            description = "Detecta descuentos del 40%+ en vuelos internacionales directos.",
            prompt = "Monitorea caídas de tarifas del 40 % o más en vuelos internacionales directos",
            includeCriteria = "Reserva directa con aerolínea, descuento verificado",
            excludeCriteria = "Ofertas caducadas, agregadores spam"
        ),
        RadarTemplateItem(
            id = "job_remote_kotlin",
            category = RadarCategory.JOBS,
            title = "Empleos Kotlin remotos",
            description = "Vacantes Android Kotlin 100% remotas con salario publicado.",
            prompt = "Rastrea empleos Senior Android Kotlin Compose 100 % remotos con salario visible",
            includeCriteria = "Remoto total, rango salarial publicado, contratación directa",
            excludeCriteria = "Spam de reclutadores, prácticas no pagadas"
        ),
        RadarTemplateItem(
            id = "job_scholarships",
            category = RadarCategory.JOBS,
            title = "Becas totalmente financiadas",
            description = "Alertas al abrir becas internacionales con fecha límite.",
            prompt = "Avísame cuando abran becas de Máster o Doctorado 100 % financiadas con fecha límite",
            includeCriteria = "Financiación completa, convocatoria abierta, universidad oficial",
            excludeCriteria = "Guías antiguas, convocatorias cerradas"
        ),
        RadarTemplateItem(
            id = "tech_gemini_releases",
            category = RadarCategory.TECH,
            title = "Lanzamientos de modelos IA",
            description = "Anuncios oficiales de modelos IA, precios y APIs.",
            prompt = "Monitorea lanzamientos oficiales de Gemini y modelos de IA con precios de API",
            includeCriteria = "Anuncio oficial, paper científico o documentación de desarrollo",
            excludeCriteria = "Rumores sin confirmar, clickbait"
        ),
        RadarTemplateItem(
            id = "tech_zero_day",
            category = RadarCategory.TECH,
            title = "Alertas críticas CVE",
            description = "Vulnerabilidades graves y parches oficiales en la nube y Android.",
            prompt = "Vigila avisos críticos CVE con enlace oficial de parche para Android y cloud",
            includeCriteria = "ID de CVE, severidad alta/crítica, URL oficial del parche",
            excludeCriteria = "Especulación sin aviso oficial"
        ),
        RadarTemplateItem(
            id = "fin_earnings",
            category = RadarCategory.FINANCE,
            title = "Resultados trimestrales Tech",
            description = "Resumen de ingresos, beneficios y previsiones oficiales.",
            prompt = "Avísame cuando grandes tecnológicas publiquen resultados trimestrales frente al consenso",
            includeCriteria = "Reporte oficial de resultados, ingresos y BPA",
            excludeCriteria = "Artículos de opinión previos"
        ),
        RadarTemplateItem(
            id = "fin_rate_decisions",
            category = RadarCategory.FINANCE,
            title = "Decisiones de bancos centrales",
            description = "Tipos de interés Fed/BCE y comunicados oficiales.",
            prompt = "Monitorea decisiones de tipos de interés de la Fed y el BCE con comunicado oficial",
            includeCriteria = "Comunicado oficial del banco central, cambio en puntos básicos",
            excludeCriteria = "Especulación previa a la reunión"
        ),
        RadarTemplateItem(
            id = "sports_transfers",
            category = RadarCategory.SPORTS,
            title = "Fichajes oficiales confirmados",
            description = "Solo fichajes confirmados por clubes, sin rumores.",
            prompt = "Avísame solo ante fichajes oficiales confirmados con cifra y duración de contrato",
            includeCriteria = "Confirmación oficial del club, acuerdo firmado",
            excludeCriteria = "Rumores de mercado, especulaciones"
        ),
        RadarTemplateItem(
            id = "sports_tickets",
            category = RadarCategory.SPORTS,
            title = "Venta oficial de entradas",
            description = "Señal temprana al abrir taquillas oficiales de finales.",
            prompt = "Monitorea la apertura oficial de venta de entradas para grandes finales internacionales",
            includeCriteria = "Taquilla oficial abierta, enlace directo de compra",
            excludeCriteria = "Reventa especulativa"
        ),
        RadarTemplateItem(
            id = "comp_pricing",
            category = RadarCategory.COMPETITORS,
            title = "Cambios de precios rivales",
            description = "Actualizaciones de tarifas y planes de competidores SaaS.",
            prompt = "Vigila cambios en precios y nuevos planes de suscripción de competidores SaaS",
            includeCriteria = "Cambio de precio, nuevo plan, changelog oficial",
            excludeCriteria = "Entradas genéricas de blog SEO"
        ),
        RadarTemplateItem(
            id = "comp_brand_mentions",
            category = RadarCategory.COMPETITORS,
            title = "Reseñas y menciones clave",
            description = "Análisis técnicos profundos y comparativas de marca.",
            prompt = "Rastrea análisis técnicos profundos y comparativas que mencionen nuestra marca",
            includeCriteria = "Reseña sustancial o caso de estudio",
            excludeCriteria = "Directorios automáticos, spam"
        )
    )

    private val templatesPt = listOf(
        RadarTemplateItem(
            id = "deal_macbook",
            category = RadarCategory.DEALS,
            title = "Quedas de preço Tech",
            description = "Monitore notebooks e dispositivos abaixo do preço-alvo.",
            prompt = "Avise-me quando o MacBook Pro M4 cair abaixo de US$ 1400 em loja oficial",
            includeCriteria = "Loja oficial ou revendedor autorizado, novo, em estoque",
            excludeCriteria = "Usado, recondicionado, capas, blogs de afiliados"
        ),
        RadarTemplateItem(
            id = "deal_flights",
            category = RadarCategory.DEALS,
            title = "Ofertas relâmpago de voos",
            description = "Descontos de 40%+ em passagens internacionais diretas.",
            prompt = "Monitore quedas de 40% ou mais em passagens aéreas internacionais diretas",
            includeCriteria = "Reserva direta na companhia aérea, desconto real",
            excludeCriteria = "Promoções expiradas, agregadores duvidosos"
        ),
        RadarTemplateItem(
            id = "job_remote_kotlin",
            category = RadarCategory.JOBS,
            title = "Vagas Kotlin remotas",
            description = "Posições Android Kotlin 100% remotas com salário.",
            prompt = "Acompanhe vagas Senior Android Kotlin Compose 100% remotas com faixa salarial",
            includeCriteria = "Trabalho totalmente remoto, salário informado, contratação direta",
            excludeCriteria = "Spam de recrutadores, estágios não pagos"
        ),
        RadarTemplateItem(
            id = "job_scholarships",
            category = RadarCategory.JOBS,
            title = "Bolsas integrais no exterior",
            description = "Alertas na abertura de bolsas com financiamento completo.",
            prompt = "Avise-me quando abrirem bolsas integrais de Mestrado ou Doutorado com prazo final",
            includeCriteria = "Financiamento integral, inscrições abertas, universidade oficial",
            excludeCriteria = "Guias antigos, editais encerrados"
        ),
        RadarTemplateItem(
            id = "tech_gemini_releases",
            category = RadarCategory.TECH,
            title = "Lançamentos de modelos IA",
            description = "Anúncios oficiais de modelos, preços e documentação.",
            prompt = "Monitore lançamentos oficiais de modelos Gemini e IA de ponta com preços de API",
            includeCriteria = "Anúncio oficial, artigo científico ou documentação oficial",
            excludeCriteria = "Rumores não confirmados, clickbait"
        ),
        RadarTemplateItem(
            id = "tech_zero_day",
            category = RadarCategory.TECH,
            title = "Alertas críticos de CVE",
            description = "Falhas graves e patches oficiais para Android e nuvem.",
            prompt = "Monitore alertas críticos CVE com link oficial de correção para Android e cloud",
            includeCriteria = "Código CVE, severidade alta/crítica, URL oficial de patch",
            excludeCriteria = "Especulação sem boletim oficial"
        ),
        RadarTemplateItem(
            id = "fin_earnings",
            category = RadarCategory.FINANCE,
            title = "Balanços e lucros Tech",
            description = "Resumo imediato de receita e projeções trimestrais.",
            prompt = "Avise-me quando grandes empresas de tecnologia divulgarem resultados trimestrais",
            includeCriteria = "Comunicado oficial de resultados, receita e lucro por ação",
            excludeCriteria = "Artigos opinativos pré-balanço"
        ),
        RadarTemplateItem(
            id = "fin_rate_decisions",
            category = RadarCategory.FINANCE,
            title = "Decisões de bancos centrais",
            description = "Taxas de juros do Fed/BCE e comunicados oficiais.",
            prompt = "Monitore decisões de taxa de juros do Fed e BCE com comunicados oficiais",
            includeCriteria = "Nota oficial do banco central, variação em pontos-base",
            excludeCriteria = "Especulação pré-reunião"
        ),
        RadarTemplateItem(
            id = "sports_transfers",
            category = RadarCategory.SPORTS,
            title = "Transferências oficiais",
            description = "Apenas contratações confirmadas pelos clubes, zero boato.",
            prompt = "Avise-me apenas sobre transferências oficiais confirmadas com valor e contrato",
            includeCriteria = "Confirmação oficial do clube, contrato assinado",
            excludeCriteria = "Boatos de mercado, colunas de fofoca"
        ),
        RadarTemplateItem(
            id = "sports_tickets",
            category = RadarCategory.SPORTS,
            title = "Abertura de ingressos",
            description = "Sinal precoce na abertura oficial de bilheterias.",
            prompt = "Monitore a abertura oficial de venda de ingressos para grandes finais internacionais",
            includeCriteria = "Bilheteria oficial aberta, link direto de compra",
            excludeCriteria = "Sites de cambistas e revenda"
        ),
        RadarTemplateItem(
            id = "comp_pricing",
            category = RadarCategory.COMPETITORS,
            title = "Preços de concorrentes",
            description = "Mudanças de planos e preços em concorrentes SaaS.",
            prompt = "Monitore alterações em páginas de preços e novos planos de concorrentes SaaS",
            includeCriteria = "Mudança de preço, novo plano, changelog oficial",
            excludeCriteria = "Posts genéricos de SEO"
        ),
        RadarTemplateItem(
            id = "comp_brand_mentions",
            category = RadarCategory.COMPETITORS,
            title = "Avaliações de marca",
            description = "Reviews técnicos aprofundados e comparativos reais.",
            prompt = "Acompanhe análises técnicas aprofundadas e comparativos citando nossa marca",
            includeCriteria = "Análise aprofundada ou estudo de caso",
            excludeCriteria = "Diretórios automáticos, conteúdo pago"
        )
    )

    private val templatesDe = listOf(
        RadarTemplateItem(
            id = "deal_macbook",
            category = RadarCategory.DEALS,
            title = "Tech-Preisstürze",
            description = "Flaggschiff-Hardware unter Zielpreis bei offiziellen Händlern.",
            prompt = "Benachrichtige mich, wenn das MacBook Pro M4 bei einem offiziellen Händler unter 1400 € fällt",
            includeCriteria = "Offizieller Shop oder autorisierter Händler, neu, lieferbar",
            excludeCriteria = "Gebraucht, generalüberholt, Zubehör, Affiliate-Blogs"
        ),
        RadarTemplateItem(
            id = "deal_flights",
            category = RadarCategory.DEALS,
            title = "Flug-Blitzangebote",
            description = "Direktflüge mit mindestens 40 % Rabatt sofort erfassen.",
            prompt = "Überwache Preisnachlässe von 40 % oder mehr bei internationalen Direktflügen",
            includeCriteria = "Direktbuchung bei der Airline, bestätigter Rabatt",
            excludeCriteria = "Abgelaufene Deals, unseriöse Portale"
        ),
        RadarTemplateItem(
            id = "job_remote_kotlin",
            category = RadarCategory.JOBS,
            title = "Remote Kotlin-Jobs",
            description = "Vollzeit-Remote-Stellen für Android Kotlin mit Gehaltsangabe.",
            prompt = "Finde 100 % Remote-Stellen für Senior Android Kotlin Compose mit Gehaltsspanne",
            includeCriteria = "Vollständig remote, Gehalt angegeben, Direkteinstellung",
            excludeCriteria = "Recruiter-Spam, unbezahlte Praktika"
        ),
        RadarTemplateItem(
            id = "job_scholarships",
            category = RadarCategory.JOBS,
            title = "Vollstipendien weltweit",
            description = "Frühwarnung bei Öffnung internationaler Förderprogramme.",
            prompt = "Melde mir den Start vollfinanzierter Master- oder Promotionsstipendien samt Frist",
            includeCriteria = "Vollfinanzierung, offene Bewerbungsphase, offizielle Hochschule",
            excludeCriteria = "Veraltete Ratgeber, abgelaufene Fristen"
        ),
        RadarTemplateItem(
            id = "tech_gemini_releases",
            category = RadarCategory.TECH,
            title = "KI-Modell- & API-Releases",
            description = "Offizielle Modellstarts, API-Preise und Benchmarks.",
            prompt = "Überwache offizielle Ankündigungen neuer Gemini- und KI-Modelle samt API-Preisen",
            includeCriteria = "Offizielle Ankündigung, Forschungspapier oder Entwickler-Doku",
            excludeCriteria = "Unbestätigte Gerüchte, Clickbait"
        ),
        RadarTemplateItem(
            id = "tech_zero_day",
            category = RadarCategory.TECH,
            title = "Kritische CVE-Warnungen",
            description = "Schwere Sicherheitslücken samt offiziellem Patch.",
            prompt = "Überwache kritische CVE-Sicherheitsmeldungen mit offiziellem Patch für Android und Cloud",
            includeCriteria = "CVE-Kennung, hoher/kritischer Schweregrad, offizieller Patch-Link",
            excludeCriteria = "Spekulationen ohne Sicherheitsmeldung"
        ),
        RadarTemplateItem(
            id = "fin_earnings",
            category = RadarCategory.FINANCE,
            title = "Tech-Quartalszahlen",
            description = "Sofortbericht zu Umsatz, Gewinn und Ausblick.",
            prompt = "Benachrichtige mich bei Quartalszahlen großer Tech-Konzerne im Vergleich zu Erwartungen",
            includeCriteria = "Offizieller Quartalsbericht, Umsatz- und EPS-Zahlen",
            excludeCriteria = "Meinungsartikel vor Bekanntgabe"
        ),
        RadarTemplateItem(
            id = "fin_rate_decisions",
            category = RadarCategory.FINANCE,
            title = "Zinsentscheide Zentralbanken",
            description = "Fed- und EZB-Leitzinsen unmittelbar bei Veröffentlichung.",
            prompt = "Überwache Zinsentscheidungen von Fed und EZB sowie offizielle Statements",
            includeCriteria = "Offizielle Zentralbank-Mitteilung, genaue Basispunkt-Änderung",
            excludeCriteria = "Spekulationen vor der Sitzung"
        ),
        RadarTemplateItem(
            id = "sports_transfers",
            category = RadarCategory.SPORTS,
            title = "Offizielle Vereinswechsel",
            description = "Nur bestätigte Transfers mit Ablöse und Laufzeit.",
            prompt = "Melde mir nur offiziell bestätigte Fußball-Transfers mit Ablöse und Vertragslaufzeit",
            includeCriteria = "Offizielle Vereinsbestätigung, unterschriebener Vertrag",
            excludeCriteria = "Transfergerüchte, Klatschspalten"
        ),
        RadarTemplateItem(
            id = "sports_tickets",
            category = RadarCategory.SPORTS,
            title = "Ticket-Verkaufsstarts",
            description = "Frühsignal beim Start offizieller Turnier-Kontingente.",
            prompt = "Überwache den offiziellen Verkaufsstart von Tickets für große internationale Finals",
            includeCriteria = "Offizieller Ticketshop geöffnet, direkter Kauflink",
            excludeCriteria = "Schwarzmarkt- und Weiterverkaufsportale"
        ),
        RadarTemplateItem(
            id = "comp_pricing",
            category = RadarCategory.COMPETITORS,
            title = "Wettbewerber-Preise",
            description = "Tarifänderungen und neue Funktionen bei Konkurrenten.",
            prompt = "Überwache Preisänderungen und neue Abo-Stufen bei SaaS- und KI-Wettbewerbern",
            includeCriteria = "Preisänderung, neuer Tarif, offizielles Changelog",
            excludeCriteria = "Generische SEO-Blogbeiträge"
        ),
        RadarTemplateItem(
            id = "comp_brand_mentions",
            category = RadarCategory.COMPETITORS,
            title = "Tiefgehende Marken-Reviews",
            description = "Fundierte Testberichte und Produktvergleiche.",
            prompt = "Verfolge fundierte technische Testberichte und Vergleiche zu unserer Marke",
            includeCriteria = "Substantieller Testbericht oder Fallstudie",
            excludeCriteria = "Automatische Verzeichnisse, bezahlte Werbung"
        )
    )

    private val templatesIt = listOf(
        RadarTemplateItem(
            id = "deal_macbook",
            category = RadarCategory.DEALS,
            title = "Cali di prezzo Tech",
            description = "Monitora laptop e dispositivi sotto la soglia negli store ufficiali.",
            prompt = "Avvisami quando MacBook Pro M4 scende sotto 1400 € in uno store ufficiale",
            includeCriteria = "Store ufficiale o rivenditore autorizzato, nuovo, disponibile",
            excludeCriteria = "Usato, ricondizionato, custodie, blog affiliati"
        ),
        RadarTemplateItem(
            id = "deal_flights",
            category = RadarCategory.DEALS,
            title = "Offerte lampo voli",
            description = "Sconti dal 40% sui voli internazionali diretti.",
            prompt = "Monitora cali tariffari dal 40% in su sui voli internazionali diretti",
            includeCriteria = "Prenotazione diretta con compagnia aerea, sconto verificato",
            excludeCriteria = "Offerte scadute, aggregatori inaffidabili"
        ),
        RadarTemplateItem(
            id = "job_remote_kotlin",
            category = RadarCategory.JOBS,
            title = "Lavori remoti Kotlin",
            description = "Ruoli Android Kotlin full-remote con RAL indicata.",
            prompt = "Monitora posizioni Senior Android Kotlin Compose 100% remote con RAL pubblicata",
            includeCriteria = "Full-remote, fascia salariale indicata, assunzione diretta",
            excludeCriteria = "Spam di recruiter, stage non retribuiti"
        ),
        RadarTemplateItem(
            id = "job_scholarships",
            category = RadarCategory.JOBS,
            title = "Borse di studio complete",
            description = "Avvisi all'apertura di bandi internazionali finanziati.",
            prompt = "Avvisami all'apertura di borse di studio Master o PhD a copertura totale con scadenza",
            includeCriteria = "Copertura totale, bando aperto, università ufficiale",
            excludeCriteria = "Guide datate, bandi chiusi"
        ),
        RadarTemplateItem(
            id = "tech_gemini_releases",
            category = RadarCategory.TECH,
            title = "Uscite modelli IA & API",
            description = "Annunci ufficiali di nuovi modelli, prezzi e benchmark.",
            prompt = "Monitora lanci ufficiali di Gemini e modelli IA con dettagli sui prezzi API",
            includeCriteria = "Annuncio ufficiale, paper scientifico o documentazione dev",
            excludeCriteria = "Indiscrezioni non verificate, clickbait"
        ),
        RadarTemplateItem(
            id = "tech_zero_day",
            category = RadarCategory.TECH,
            title = "Avvisi critici CVE",
            description = "Vulnerabilità critiche e patch ufficiali Android/cloud.",
            prompt = "Monitora avvisi critici CVE con link alla patch ufficiale per Android e cloud",
            includeCriteria = "Codice CVE, gravità alta/critica, URL ufficiale della patch",
            excludeCriteria = "Speculazioni prive di bollettino ufficiale"
        ),
        RadarTemplateItem(
            id = "fin_earnings",
            category = RadarCategory.FINANCE,
            title = "Trimestrali Tech",
            description = "Sintesi immediata di ricavi, utili e guidance.",
            prompt = "Avvisami alla pubblicazione delle trimestrali delle big tech rispetto al consenso",
            includeCriteria = "Comunicato ufficiale sugli utili, ricavi e EPS",
            excludeCriteria = "Articoli d'opinione pre-trimestrale"
        ),
        RadarTemplateItem(
            id = "fin_rate_decisions",
            category = RadarCategory.FINANCE,
            title = "Decisioni banche centrali",
            description = "Tassi Fed/BCE e comunicati ufficiali in tempo reale.",
            prompt = "Monitora decisioni sui tassi di Fed e BCE e relativi comunicati ufficiali",
            includeCriteria = "Comunicato ufficiale banca centrale, variazione in punti base",
            excludeCriteria = "Previsioni pre-riunione"
        ),
        RadarTemplateItem(
            id = "sports_transfers",
            category = RadarCategory.SPORTS,
            title = "Trasferimenti ufficiali",
            description = "Solo firme confermate dai club, zero indiscrezioni.",
            prompt = "Avvisami solo per trasferimenti calcistici ufficiali con cifre e durata contratto",
            includeCriteria = "Conferma ufficiale del club, firma depositata",
            excludeCriteria = "Voci di mercato, indiscrezioni"
        ),
        RadarTemplateItem(
            id = "sports_tickets",
            category = RadarCategory.SPORTS,
            title = "Apertura biglietti eventi",
            description = "Segnale precoce all'apertura delle biglietterie ufficiali.",
            prompt = "Monitora l'apertura ufficiale delle biglietterie per le grandi finali internazionali",
            includeCriteria = "Biglietteria ufficiale aperta, link diretto d'acquisto",
            excludeCriteria = "Siti di bagarinaggio e rivendita"
        ),
        RadarTemplateItem(
            id = "comp_pricing",
            category = RadarCategory.COMPETITORS,
            title = "Prezzi dei concorrenti",
            description = "Aggiornamenti di piani e listini dei competitor SaaS.",
            prompt = "Monitora aggiornamenti dei listini e nuovi piani dei competitor SaaS e IA",
            includeCriteria = "Variazione di prezzo, nuovo piano, changelog ufficiale",
            excludeCriteria = "Articoli SEO generici"
        ),
        RadarTemplateItem(
            id = "comp_brand_mentions",
            category = RadarCategory.COMPETITORS,
            title = "Recensioni e confronti",
            description = "Analisi tecniche approfondite sul nostro brand.",
            prompt = "Traccia recensioni tecniche approfondite e confronti che citano il nostro brand",
            includeCriteria = "Recensione approfondita o caso studio",
            excludeCriteria = "Directory automatiche, contenuti sponsorizzati"
        )
    )
}
