# Architecture du POC bancaire

![Architecture du POC bancaire](architecture.png)

Chaque agrégat valide ses commandes et reconstruit son état à partir des événements conservés dans Axon Server. Les projections H2 répondent aux consultations REST et MCP. Les outils exposés au chatbot consultent uniquement les projections.

```mermaid
classDiagram
    direction LR
    class Beneficiaire {
        -id: UUID
        -nom: String
        -prenom: String
        -rib: String
        -type: TypePersonne
        +creer(commande)
        -verifierRib(rib) bool
    }
    class Virement {
        -id: UUID
        -beneficiaireId: UUID
        -ribSource: String
        -montant: BigDecimal
        -description: String
        -date: Instant
        -type: TypeVirement
        -etat: EtatVirement
        +creer(commande)
        +modifierEtat(commande)
        -verifierSolde(rib, montant) bool
    }
    class TypePersonne {
        <<enumeration>>
        PHYSIQUE
        MORALE
    }
    class TypeVirement {
        <<enumeration>>
        NORMAL
        INSTANTANE
    }
    class EtatVirement {
        <<enumeration>>
        PENDING
        EXECUTED
        REJECTED
        CANCELED
    }
    class ProjectionBeneficiaire
    class ProjectionVirement
    Virement "*" --> "1" Beneficiaire : beneficiaireId
    Beneficiaire --> TypePersonne : type
    Virement --> TypeVirement : type
    Virement --> EtatVirement : état courant
    Beneficiaire ..> ProjectionBeneficiaire : BeneficiaireCree
    Virement ..> ProjectionVirement : VirementCree et EtatVirementModifie
```

Un virement est créé dans l’état `PENDING`. Un virement en attente peut être exécuté, rejeté ou annulé. Les trois états résultants sont terminaux.
