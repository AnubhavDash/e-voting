/*
 * (c) Copyright 2025 Swiss Post Ltd.
 */
import {Component, inject, OnInit} from '@angular/core';
import {ActivatedRoute, RouterModule} from '@angular/router';
import {ExternalHeaderComponent, ExternalHeaderConfiguration} from "e-voting-libraries-ui-kit";
import {TranslateService} from "@ngx-translate/core";
import {filter, map} from "rxjs";
import {TenantConfigurationService} from "@vp/landing-page-data-access";
import {FaviconService} from "@vp/shared-ui-services";
import {FooterComponent} from "@vp/shared-ui-components";
import {FooterElement} from "@vp/shared-util-types";

@Component({
	imports: [RouterModule, ExternalHeaderComponent, FooterComponent],
	selector: 'lp-root',
	templateUrl: './app.component.html',
	standalone: true
})
export class AppComponent implements OnInit {
	private readonly route = inject(ActivatedRoute);
	readonly translate: TranslateService = inject(TranslateService);
	private readonly configurationService: TenantConfigurationService = inject(TenantConfigurationService);
	private readonly faviconService = inject(FaviconService);
	headerConfig: ExternalHeaderConfiguration | undefined;
	footerConfig!: FooterElement[];

	constructor() {
		this.configurationService.getHeaderConfiguration().subscribe(configuration => this.headerConfig = configuration);
		this.configurationService.getFooterConfiguration().subscribe(configuration => this.footerConfig = configuration);
		this.translate.addLangs(['it', 'de', 'fr', 'rm']);
		this.translate.setDefaultLang('de');
		this.translate.use('de');

		this.configurationService.getFavicon().subscribe(favicon => this.faviconService.setFavicon(favicon));
	}

	ngOnInit() {
		this.route.queryParamMap
			.pipe(
				map(params => params.get('lang')),
				filter((lang): lang is string => lang !== null)
			)
	}
}
