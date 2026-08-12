package com.enfos.takehome.reporting.data;

import java.util.List;

/**
 * Static vocabularies the {@link MockDataGenerator} draws from.
 *
 * <p>Kept separate from the generator so that the generation <em>logic</em> stays readable and the
 * generation <em>data</em> stays reviewable. Nothing here is random; randomness is applied by the
 * generator when selecting from these lists.
 *
 * <p>The department table carries a relative {@code weight} used to distribute headcount. Uniform
 * department sizes are the clearest tell that a dataset is synthetic, so Engineering ends up an
 * order of magnitude larger than Facilities, as it would in a real mid-size company. Each
 * department also carries its own job-title vocabulary, so a Legal employee is never a "DevOps
 * Engineer".
 */
public final class SeedCatalog {

    private SeedCatalog() {
        // Static vocabulary holder; not instantiable.
    }

    /**
     * One department's seed values.
     *
     * @param name     display name
     * @param location primary office
     * @param weight   relative share of total headcount
     * @param roles    job titles available within this department
     */
    public record DepartmentSeed(String name, String location, int weight, List<String> roles) {}

    /**
     * The departments to generate, in display order.
     *
     * <p>Weights sum to 105; with 750 users that yields roughly 143 engineers down to 14 facilities
     * staff.
     */
    public static final List<DepartmentSeed> DEPARTMENTS = List.of(
            new DepartmentSeed("Engineering", "Austin, TX", 20, List.of(
                    "Software Engineer", "Senior Software Engineer", "Staff Engineer",
                    "Engineering Manager", "QA Engineer", "Site Reliability Engineer")),
            new DepartmentSeed("Sales", "Chicago, IL", 13, List.of(
                    "Account Executive", "Senior Account Executive", "Sales Development Rep",
                    "Regional Sales Manager", "Solutions Consultant")),
            new DepartmentSeed("Customer Success", "Denver, CO", 9, List.of(
                    "Customer Success Manager", "Onboarding Specialist",
                    "Renewals Manager", "Customer Success Director")),
            new DepartmentSeed("Support", "Phoenix, AZ", 8, List.of(
                    "Support Engineer", "Senior Support Engineer",
                    "Support Team Lead", "Technical Account Manager")),
            new DepartmentSeed("Marketing", "New York, NY", 7, List.of(
                    "Content Strategist", "Demand Generation Manager",
                    "Product Marketing Manager", "Brand Designer", "Marketing Director")),
            new DepartmentSeed("Operations", "Dallas, TX", 6, List.of(
                    "Business Operations Analyst", "Operations Manager",
                    "Program Manager", "Chief of Staff")),
            new DepartmentSeed("Product", "San Francisco, CA", 5, List.of(
                    "Product Manager", "Senior Product Manager",
                    "Technical Product Manager", "Director of Product")),
            new DepartmentSeed("Finance", "New York, NY", 5, List.of(
                    "Financial Analyst", "Senior Financial Analyst",
                    "Controller", "Accounts Payable Specialist", "Finance Manager")),
            new DepartmentSeed("Information Technology", "Austin, TX", 5, List.of(
                    "IT Support Specialist", "Systems Administrator",
                    "Network Engineer", "IT Manager")),
            new DepartmentSeed("Human Resources", "Atlanta, GA", 4, List.of(
                    "Recruiter", "HR Business Partner",
                    "People Operations Coordinator", "Head of People")),
            new DepartmentSeed("Data & Analytics", "Seattle, WA", 4, List.of(
                    "Data Analyst", "Data Engineer",
                    "Analytics Engineer", "Data Science Manager")),
            new DepartmentSeed("Research & Development", "Boston, MA", 4, List.of(
                    "Research Engineer", "Applied Scientist",
                    "Prototype Engineer", "R&D Manager")),
            new DepartmentSeed("Legal", "Washington, DC", 3, List.of(
                    "Corporate Counsel", "Paralegal",
                    "Contracts Manager", "General Counsel")),
            new DepartmentSeed("Security", "Seattle, WA", 3, List.of(
                    "Security Engineer", "Security Analyst",
                    "Incident Response Lead", "Head of Security")),
            new DepartmentSeed("Design", "Portland, OR", 3, List.of(
                    "Product Designer", "Senior Product Designer",
                    "UX Researcher", "Design Manager")),
            new DepartmentSeed("Procurement", "Columbus, OH", 2, List.of(
                    "Procurement Specialist", "Vendor Manager", "Procurement Director")),
            new DepartmentSeed("Compliance", "Washington, DC", 2, List.of(
                    "Compliance Analyst", "Risk Manager", "Compliance Officer")),
            new DepartmentSeed("Facilities", "Dallas, TX", 2, List.of(
                    "Facilities Coordinator", "Workplace Manager", "Facilities Technician")));

    /** Job titles that indicate seniority, preferred when choosing a department manager. */
    public static final List<String> MANAGERIAL_TITLE_MARKERS =
            List.of("Manager", "Director", "Head", "Lead", "Counsel", "Controller", "Officer");

    public static final List<String> FIRST_NAMES = List.of(
            "Alice", "Marcus", "Priya", "Diego", "Hannah", "Omar", "Yuki", "Sofia",
            "Ethan", "Amara", "Lucas", "Nadia", "Felix", "Ingrid", "Rohan", "Clara",
            "Tobias", "Leila", "Mateo", "Freya", "Jonas", "Anika", "Idris", "Elena",
            "Kofi", "Maren", "Ravi", "Bianca", "Soren", "Tamsin", "Hugo", "Noor",
            "Casper", "Ivy", "Emeka", "Saoirse", "Milo", "Zara", "Anton", "Delphine",
            "Rafael", "Greta", "Kenji", "Rosalind", "Amir", "Wren", "Tobin", "Cordelia",
            "Nils", "Aisha", "Bram", "Juniper", "Osman", "Marguerite", "Dev", "Thea",
            "Callum", "Xiomara", "Reuben", "Astrid");

    public static final List<String> LAST_NAMES = List.of(
            "Nguyen", "Feld", "Ramachandran", "Okonkwo", "Lindqvist", "Haddad", "Tanaka",
            "Moreau", "Whitfield", "Castellanos", "Bergstrom", "Adeyemi", "Kowalski", "Vance",
            "Iyer", "Petrov", "Dubois", "Alvarado", "Sandoval", "Ferreira", "Novak", "Mbeki",
            "Halvorsen", "Rossi", "Bhatt", "Lindgren", "Quintero", "Serrano", "Achterberg",
            "Dimitrov", "Falk", "Osei", "Marchetti", "Vasquez", "Lindholm", "Rahman",
            "Beaumont", "Szabo", "Kaur", "Oyelaran", "Thorne", "Grimaldi", "Ainsworth",
            "Delacroix", "Farrow", "Nakamura", "Villalobos", "Broderick", "Sinclair", "Ozdemir");

    /** First half of a generated project name. */
    public static final List<String> PROJECT_CODENAMES = List.of(
            "Atlas", "Beacon", "Cobalt", "Draft", "Ember", "Fathom", "Granite", "Harbor",
            "Ironwood", "Juniper", "Keystone", "Lantern", "Meridian", "Northwind", "Obsidian",
            "Pinnacle", "Quarry", "Redwood", "Summit", "Tidewater", "Umbra", "Verdant",
            "Wayfarer", "Yardarm", "Zenith", "Alder", "Bastion", "Clearwater", "Dovetail",
            "Everest", "Foundry", "Gaslight", "Halcyon", "Ivory", "Jetstream", "Kingfisher",
            "Lodestar", "Mainsail", "Nightjar", "Overland");

    /** Second half of a generated project name. */
    public static final List<String> PROJECT_NOUNS = List.of(
            "Migration", "Rollout", "Redesign", "Consolidation", "Integration", "Refresh",
            "Modernization", "Expansion", "Automation", "Rebuild", "Pilot", "Audit");

    private static final int TOTAL_WEIGHT =
            DEPARTMENTS.stream().mapToInt(DepartmentSeed::weight).sum();

    /**
     * Sum of the weights of the first {@code count} departments.
     *
     * @param count how many departments from the head of the list are in play
     * @return the combined weight, used to apportion headcount
     */
    public static int totalWeight(int count) {
        if (count == DEPARTMENTS.size()) {
            return TOTAL_WEIGHT;
        }
        return DEPARTMENTS.subList(0, count).stream().mapToInt(DepartmentSeed::weight).sum();
    }
}
