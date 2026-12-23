package com.dohmazoor.app.data

enum class KashmirCategory(val labelEn: String, val labelHi: String, val emoji: String) {
    ARTISAN("Srinagar Artisans", "श्रीनगर कारीगर", "🧶"),
    DOCTOR("Doctors & Hospitals", "डॉक्टर / अस्पताल", "🏥"),
    ENGINEER("Engineers & Tech", "इंजीनियर / निर्माण", "⚙️"),
    EMERGENCY("Emergency", "आपातकालीन", "🚨")
}

data class KashmirContact(
    val id: String,
    val name: String,
    val category: KashmirCategory,
    val specialty: String,
    val city: String,
    val phone: String,
    val alternatePhone: String = "",
    val email: String = "",
    val note: String,
    val source: String
)

/**
 * Curated public official/clinic/institution directory for Jammu & Kashmir.
 * All phone numbers and emails are sourced directly from publicly listed official portals.
 */
object KashmirDirectory {

    val contacts: List<KashmirContact> = listOf(
        // --- SRINAGAR ARTISAN & CRAFT HUBS ---
        KashmirContact(
            id = "ka_handicrafts_kashmir",
            name = "Directorate of Handicrafts & Handloom, Kashmir",
            category = KashmirCategory.ARTISAN,
            specialty = "Artisan Registration, Craft Clusters & Pashmina/Carpet Support",
            city = "Kashmir Haat, Exhibition Grounds, Srinagar",
            phone = "01942472065",
            alternatePhone = "01942470605",
            email = "dir.handicraft@jk.gov.in",
            note = "Official Kashmir head office for artisan cards, GI crafts, training & craft directories.",
            source = "dohh.jk.gov.in"
        ),
        KashmirContact(
            id = "ka_cdi_srinagar",
            name = "Craft Development Institute (CDI) Srinagar",
            category = KashmirCategory.ARTISAN,
            specialty = "GI Testing, Sozni, Kani, Papier-Mâché & Artisan Development",
            city = "Nowshera, Srinagar",
            phone = "01942411430",
            alternatePhone = "01942411772",
            email = "cdi.jk@jk.gov.in",
            note = "Premier institute supporting Kashmiri craftspeople, design innovation & GI certification.",
            source = "industriescommerce.jk.gov.in"
        ),
        KashmirContact(
            id = "ka_ptqcc",
            name = "Pashmina Testing & Quality Certification Centre",
            category = KashmirCategory.ARTISAN,
            specialty = "Authentic Kashmir Pashmina GI Lab & Certification",
            city = "Nowshera, Srinagar",
            phone = "07780842598",
            email = "ptqcc2013@gmail.com",
            note = "CDI Pashmina GI quality lab verifying genuine hand-spun Kashmiri Pashmina.",
            source = "cdiptqccgi.com"
        ),
        KashmirContact(
            id = "ka_iict_srinagar",
            name = "Indian Institute of Carpet Technology (IICT)",
            category = KashmirCategory.ARTISAN,
            specialty = "Hand-Knotted Carpet Weavers, Design & GI Tagging",
            city = "Bagh-i-Ali Mardan Khan, Nowshera, Srinagar",
            phone = "01942428636",
            alternatePhone = "01942411143",
            email = "contact-iictsrinagar@jk.gov.in",
            note = "Official carpet craft institute connecting Srinagar carpet artisans & GI testing.",
            source = "iictsrinagar.jk.gov.in"
        ),
        KashmirContact(
            id = "ka_cepc_srinagar",
            name = "Carpet Export Promotion Council (J&K Office)",
            category = KashmirCategory.ARTISAN,
            specialty = "Kashmir Carpet Artisans, Exporters & Trade Support",
            city = "IICT Campus, Nowshera, Srinagar",
            phone = "+911942420001",
            email = "srinagar@cepc.co.in",
            note = "Regional council office supporting Srinagar hand-knotted carpet weavers & trade.",
            source = "cepc.co.in"
        ),
        KashmirContact(
            id = "ka_qc_solina",
            name = "Quality Control Wing (Handicrafts), Solina",
            category = KashmirCategory.ARTISAN,
            specialty = "Handicraft Quality Assurance & Artisan Standards",
            city = "Solina, Srinagar",
            phone = "01942313538",
            email = "qchandicrafts@gmail.com",
            note = "Deputy Director (Quality Control) office for handicraft verification & complaints.",
            source = "dohh.jk.gov.in"
        ),
        KashmirContact(
            id = "ka_industries_kashmir",
            name = "Directorate of Industries & Commerce, Kashmir",
            category = KashmirCategory.ARTISAN,
            specialty = "Small Workshops, Artisan Units & MSME Registration",
            city = "Sanat Ghar, Bemina/Qamarwari, Srinagar",
            phone = "01942493041",
            alternatePhone = "01942490018",
            email = "director-industries@jk.gov.in",
            note = "Official department for local manufacturing units, craft workshops & subsidies.",
            source = "industriescommerce.jk.gov.in"
        ),
        KashmirContact(
            id = "ka_jkedi",
            name = "J&K Entrepreneurship Dev. Institute (JKEDI)",
            category = KashmirCategory.ARTISAN,
            specialty = "Artisan Startups, Self-Employment & Skill Programs",
            city = "Sempora, Pampore (near Srinagar)",
            phone = "01933224367",
            email = "director-jkedi@jk.gov.in",
            note = "Supports skilled youth & artisans with business training and startup schemes.",
            source = "industriescommerce.jk.gov.in"
        ),
        KashmirContact(
            id = "ka_sicop_srinagar",
            name = "J&K SICOP (Small Scale Industries Corp.)",
            category = KashmirCategory.ARTISAN,
            specialty = "Raw Materials, Toolkits & Small Industry Support",
            city = "Sanat Ghar, Srinagar",
            phone = "01942493408",
            alternatePhone = "01942493407",
            email = "md.sicop@jk.gov.in",
            note = "Official raw material & marketing support body for small-scale artisans & makers.",
            source = "singlewindow.jk.gov.in"
        ),
        KashmirContact(
            id = "ka_kcci",
            name = "Kashmir Chamber of Commerce & Industry (KCCI)",
            category = KashmirCategory.ARTISAN,
            specialty = "Trade Federation, Handicraft Guilds & Business Help",
            city = "Residency Road, Srinagar",
            phone = "01942455446",
            alternatePhone = "01942452517",
            email = "thekashmirchamber@gmail.com",
            note = "Historic Srinagar trade body representing Kashmiri artisans, merchants & industry.",
            source = "eximkey.com"
        ),

        // --- DOCTORS & HOSPITALS ---
        KashmirContact(
            id = "km_skims",
            name = "SKIMS Soura",
            category = KashmirCategory.DOCTOR,
            specialty = "Apex Multi-Specialty Hospital & Specialist Doctors",
            city = "Soura, Srinagar",
            phone = "+911942401013",
            email = "contactus@skims.ac.in",
            note = "Sher-i-Kashmir Institute of Medical Sciences — cardiology, oncology, neuro, medicine & OPD exchange.",
            source = "skims.ac.in"
        ),
        KashmirContact(
            id = "km_smhs",
            name = "SMHS Hospital (GMC Srinagar)",
            category = KashmirCategory.DOCTOR,
            specialty = "General Medicine, Surgery & 24×7 Emergency",
            city = "Karan Nagar, Srinagar",
            phone = "01942504801",
            alternatePhone = "01942504793",
            email = "mssmhsh@gmail.com",
            note = "Associated hospital of Govt. Medical College Srinagar. Lab helpline: 01942504793.",
            source = "srinagar.nic.in"
        ),
        KashmirContact(
            id = "km_ssh",
            name = "Super Speciality Hospital Srinagar",
            category = KashmirCategory.DOCTOR,
            specialty = "Cardiology, Neurology, Nephrology & Urology",
            city = "Shireen Bagh, Srinagar",
            phone = "01942503247",
            email = "mssmhsh@gmail.com",
            note = "Tertiary referral hospital attached to GMC Srinagar for super-specialty doctors.",
            source = "srinagar.nic.in"
        ),
        KashmirContact(
            id = "km_bj",
            name = "Govt. Bone & Joint Hospital",
            category = KashmirCategory.DOCTOR,
            specialty = "Orthopedics, Fractures & Trauma Surgery",
            city = "Barzulla, Srinagar",
            phone = "01942430149",
            email = "msbnjhospital@gmail.com",
            note = "Dedicated orthopedic & trauma care hospital for bone injuries and joint care.",
            source = "srinagar.nic.in"
        ),
        KashmirContact(
            id = "km_ld",
            name = "Govt. Lal Ded (L.D.) Hospital",
            category = KashmirCategory.DOCTOR,
            specialty = "Obstetrics, Gynaecology & Maternity Care",
            city = "Wazir Bagh, Srinagar",
            phone = "01942313714",
            email = "ldhospitalsgr20@gmail.com",
            note = "Kashmir's main 24×7 women's & maternity hospital (GMC Srinagar).",
            source = "srinagar.nic.in"
        ),
        KashmirContact(
            id = "km_children",
            name = "Govt. Children Hospital Bemina",
            category = KashmirCategory.DOCTOR,
            specialty = "Pediatrics & Neonatal Care",
            city = "Bemina, Srinagar",
            phone = "01942491908",
            email = "childrenhospitalsgr@gmail.com",
            note = "Pediatric specialists and child emergency services.",
            source = "srinagar.nic.in"
        ),
        KashmirContact(
            id = "km_dental",
            name = "Govt. Dental College & Hospital",
            category = KashmirCategory.DOCTOR,
            specialty = "Dentistry & Oral Surgery",
            city = "Shireen Bagh, Srinagar",
            phone = "01942504701",
            email = "gdcsrinagar@gmail.com",
            note = "Dental OPD, oral medicine, orthodontics & maxillofacial surgery.",
            source = "srinagar.nic.in"
        ),
        KashmirContact(
            id = "km_paras",
            name = "Paras Health Srinagar",
            category = KashmirCategory.DOCTOR,
            specialty = "Multi-Specialty Hospital & Specialist OPD",
            city = "Dalgate, Srinagar",
            phone = "8080808069",
            alternatePhone = "+917835084930",
            email = "contact@parashospitals.com",
            note = "24×7 private multi-specialty hospital. Emergency desk: 9091790917.",
            source = "parashospitals.com"
        ),
        KashmirContact(
            id = "km_noora",
            name = "Noora Hospital Srinagar",
            category = KashmirCategory.DOCTOR,
            specialty = "Cardiology, Oncology & Gastroenterology",
            city = "Zainakote HMT, Srinagar",
            phone = "01942497600",
            alternatePhone = "18002020443",
            email = "info@noorahospital.org",
            note = "24×7 super-specialty care & ambulance toll-free: 18002020443.",
            source = "noorahospital.org"
        ),
        KashmirContact(
            id = "km_khyber",
            name = "Khyber Medical Institute Hospital",
            category = KashmirCategory.DOCTOR,
            specialty = "Multi-Specialty Private Hospital & Diagnostics",
            city = "Khayam Chowk, Srinagar",
            phone = "01942455130",
            email = "info@khyberhealthcare.com",
            note = "Specialist doctors, emergency & diagnostics in central Srinagar.",
            source = "khyberhealthcare.com"
        ),
        KashmirContact(
            id = "km_gmca",
            name = "GMC Anantnag Hospital",
            category = KashmirCategory.DOCTOR,
            specialty = "South Kashmir Govt. Medical College & Hospital",
            city = "Anantnag",
            phone = "01932227625",
            email = "Principal-gmca@jk.gov.in",
            note = "Main multi-specialty medical college & referral hospital for South Kashmir.",
            source = "gmcanantnag.ac.in"
        ),
        KashmirContact(
            id = "km_gmcb",
            name = "GMC Baramulla Hospital",
            category = KashmirCategory.DOCTOR,
            specialty = "North Kashmir Govt. Medical College & Hospital",
            city = "Kanth Bagh, Baramulla",
            phone = "01952238140",
            email = "principal-gmcb@jk.gov.in",
            note = "Largest government referral hospital in North Kashmir.",
            source = "gmcbaramulla.ac.in"
        ),

        // --- ENGINEERS, CONSULTANTS & INSTITUTIONS ---
        KashmirContact(
            id = "ke_nit",
            name = "NIT Srinagar (Engineering Hub)",
            category = KashmirCategory.ENGINEER,
            specialty = "Civil, Electrical, Mechanical, CSE & Chemical",
            city = "Hazratbal, Srinagar",
            phone = "01942422032",
            email = "director@nitsri.net",
            note = "Premier engineering institute in Kashmir for technical consultation & departments.",
            source = "srinagar.nic.in"
        ),
        KashmirContact(
            id = "ke_nit_it",
            name = "NIT Srinagar — IT & Software Dept.",
            category = KashmirCategory.ENGINEER,
            specialty = "Software, IT & Computing Engineering",
            city = "Hazratbal, Srinagar",
            phone = "01942424809",
            email = "hodit@nitsri.net",
            note = "Department office for IT, software & AI-IoT engineering inquiries.",
            source = "nitsri.ac.in"
        ),
        KashmirContact(
            id = "ke_iust",
            name = "IUST School of Engineering",
            category = KashmirCategory.ENGINEER,
            specialty = "Civil, Electrical, ECE, Mechanical & CS",
            city = "Awantipora, Pulwama",
            phone = "01933247954",
            alternatePhone = "01933247955",
            email = "info@islamicuniversity.edu.in",
            note = "Islamic University of Science & Technology — Engineering Wing & departments.",
            source = "iust.ac.in"
        ),
        KashmirContact(
            id = "ke_ssm",
            name = "SSM College of Engineering",
            category = KashmirCategory.ENGINEER,
            specialty = "Civil, Electrical, Mechanical & Computer Engg.",
            city = "Parihaspora, Pattan, Baramulla",
            phone = "+919906413186",
            alternatePhone = "+919697994705",
            email = "ssmkashmir@gmail.com",
            note = "Engineering institute serving North & Central Kashmir.",
            source = "ssmengg.edu.in"
        ),
        KashmirContact(
            id = "ke_futuristic",
            name = "Futuristic Structures",
            category = KashmirCategory.ENGINEER,
            specialty = "Structural Engineers, Architects & Building Plans",
            city = "Habbak, Hazratbal, Srinagar",
            phone = "+917780920541",
            email = "info@futuristicstructures.com",
            note = "Home, hotel & commercial structural design and building permission guidance.",
            source = "futuristicstructures.com"
        ),
        KashmirContact(
            id = "ke_pwd",
            name = "J&K PW(R&B) Department",
            category = KashmirCategory.ENGINEER,
            specialty = "Civil Engineering — Roads, Bridges & Buildings",
            city = "Srinagar / Jammu",
            phone = "01912540115",
            email = "pwd@jk.gov.in",
            note = "Public Works (Roads & Buildings) official civil engineering contact.",
            source = "pwdrb.jk.gov.in"
        ),
        KashmirContact(
            id = "ke_kpdcl",
            name = "KPDCL (Kashmir Power Engg.)",
            category = KashmirCategory.ENGINEER,
            specialty = "Electrical Supply & 24×7 Power Support",
            city = "Jehangir Chowk, Srinagar",
            phone = "18001807666",
            alternatePhone = "1912",
            email = "mdkpdcl@gmail.com",
            note = "Kashmir Power Distribution Corporation Ltd. — toll-free electricity support.",
            source = "kpdcl.jk.gov.in"
        ),
        KashmirContact(
            id = "ke_phe",
            name = "Jal Shakti (PHE) Control Room",
            category = KashmirCategory.ENGINEER,
            specialty = "Water Supply & Public Health Engineering",
            city = "Srinagar",
            phone = "01942452047",
            alternatePhone = "01942477207",
            note = "Official water supply & PHE engineering control room in Kashmir.",
            source = "jalshaktiphekashmir.in"
        ),

        // --- EMERGENCY HELPLINES ---
        KashmirContact(
            id = "em_112",
            name = "J&K Unified Emergency Helpline",
            category = KashmirCategory.EMERGENCY,
            specialty = "Police, Ambulance & Fire (24×7)",
            city = "All Jammu & Kashmir",
            phone = "112",
            note = "Works from any phone across Jammu & Kashmir for immediate emergency help.",
            source = "reasi.nic.in"
        ),
        KashmirContact(
            id = "em_108",
            name = "Free Emergency Ambulance",
            category = KashmirCategory.EMERGENCY,
            specialty = "24×7 Medical Ambulance Service",
            city = "All Jammu & Kashmir",
            phone = "108",
            alternatePhone = "102",
            note = "Dial 108 for emergency ambulance or 102 for maternal/patient transport.",
            source = "reasi.nic.in"
        ),
        KashmirContact(
            id = "em_1912",
            name = "Electricity Fault Helpline",
            category = KashmirCategory.EMERGENCY,
            specialty = "Power Outage & Electrical Emergency",
            city = "All Jammu & Kashmir",
            phone = "1912",
            note = "Official national electricity complaint & fault reporting helpline.",
            source = "pdd.jk.gov.in"
        ),
        KashmirContact(
            id = "em_101",
            name = "Fire & Emergency Services",
            category = KashmirCategory.EMERGENCY,
            specialty = "Fire Brigade & Rescue",
            city = "All Jammu & Kashmir",
            phone = "101",
            note = "24×7 fire brigade emergency dispatch.",
            source = "reasi.nic.in"
        )
    )
}
