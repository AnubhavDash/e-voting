Insert into AUTHENTICATION.PLATFORM_CERTIFICATE (ID,CERTIFICATE_CONTENT,CERTIFICATE_NAME,PLATFORM_NAME) values (PLATFORM_CERTIFICATE_SEQ.NEXTVAL,TO_CLOB(q'[{{ env_secrets.share_rootCA |  b64decode }}]'),'{{ vault_secret }} Root CA','Organization');

Insert into AUTHENTICATION.TENANT_KEYSTORE (ID,KEY_TYPE,KEYSTORE_CONTENT,PLATFORM_NAME,TENANT_ID) values (TENANT_KEYSTORE_SEQ.NEXTVAL,'ENCRYPT',TO_CLOB(q'[]')
{% set clob_list = env_secrets.authentication_tenant_au_keystore | wordwrap(100,true,'nici-danger') | split('nici-danger') %}
{% for line in clob_list %}
|| TO_CLOB(q'[{{ line }}]')
{% endfor %}
,null,'100');

