package cz.auderis.flockweave.organization;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface ResearcherRepository extends JpaRepository<Researcher, UUID> { }
