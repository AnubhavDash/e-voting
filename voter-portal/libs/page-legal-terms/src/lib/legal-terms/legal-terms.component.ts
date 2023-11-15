/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
import {Component, OnDestroy, OnInit} from '@angular/core';
import {ActivatedRoute} from '@angular/router';

import {Store} from '@ngrx/store';
import {TranslateService} from '@ngx-translate/core';
import {ConfigurationService} from '@vp/ui-services';
import {LegalTermsActions} from '@vp/ui-state';
import {AdditionalLegalTerms, BackendConfig, LegalTerms,} from '@vp/util-types';
import {filter, map, startWith, Subscription} from 'rxjs';

@Component({
    selector: 'vp-legal-terms',
    templateUrl: './legal-terms.component.html',
    styleUrls: ['./legal-terms.component.scss'],
})
export class LegalTermsComponent implements OnInit, OnDestroy {
    electionEventId!: string;
    additionalLegalTerms?: LegalTerms;
    additionalLegalTermsSubscription!: Subscription;
    private readonly libPath = 'crypto.ov-api.min.js';

    constructor(
        private readonly route: ActivatedRoute,
        private readonly store: Store,
        private readonly configuration: ConfigurationService,
        private readonly translate: TranslateService
    ) {
    }

    ngOnInit(): void {
        this.electionEventId = this.route.snapshot.paramMap.get(
            'electionEventId'
        ) as string;

        this.additionalLegalTermsSubscription = this.translate.onLangChange
            .pipe(
                startWith({lang: this.translate.currentLang}),
                map(({lang}) => {
                    const {additionalLegalTerms} = this.configuration;
                    return (
                        additionalLegalTerms &&
                        additionalLegalTerms[lang as keyof AdditionalLegalTerms]
                    );
                }),
                filter((legalTerms): legalTerms is LegalTerms => !!legalTerms)
            )
            .subscribe(
                (additionalLegalTerms) =>
                    (this.additionalLegalTerms = additionalLegalTerms)
            );
    }

    ngOnDestroy() {
        this.additionalLegalTermsSubscription.unsubscribe();
    }

    agree(): void {
        const config: BackendConfig = {
            lib: this.libPath,
            lang: this.translate.currentLang,
            electionEventId: this.electionEventId,
        };

        this.store.dispatch(LegalTermsActions.agreeClicked({config}));
    }
}
