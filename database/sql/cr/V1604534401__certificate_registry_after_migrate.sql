Insert into CERTIFICATE_REGISTRY.CERTIFICATE (ID,CERTIFICATE_CONTENT,CERTIFICATE_NAME,PLATFORM_NAME,ELECTION_EVENT_ID,TENANT_ID) values (CERTIFICATE_SEQ.NEXTVAL,TO_CLOB(q'[{{ env_secrets.share_rootCA |  b64decode }}]'),'{{ vault_secret }} Root CA','Organization',null,null);

Insert into CERTIFICATE_REGISTRY.CERTIFICATE (ID,CERTIFICATE_CONTENT,CERTIFICATE_NAME,PLATFORM_NAME,ELECTION_EVENT_ID,TENANT_ID) values (CERTIFICATE_SEQ.NEXTVAL,TO_CLOB(q'[{{ env_secrets.certificate_registry_tenant_cr_cert |  b64decode }}]'),'Tenant 100 CA','SwissPost',null,'100');
