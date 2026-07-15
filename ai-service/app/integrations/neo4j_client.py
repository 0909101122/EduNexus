from app.core.config import settings


def create_neo4j_driver():
    if not settings.neo4j_enabled or not settings.neo4j_password:
        raise RuntimeError("Neo4j integration is disabled or credentials are incomplete.")
    from neo4j import GraphDatabase

    return GraphDatabase.driver(
        settings.neo4j_uri,
        auth=(settings.neo4j_username, settings.neo4j_password),
    )
