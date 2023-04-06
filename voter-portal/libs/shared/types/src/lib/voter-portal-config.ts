/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */

import {Identification} from './identification';

export interface IVoterPortalConfig {
  identification: Identification;
  contestsCapabilities: IContestsCapabilities;
  platformRootCA: string;
  translatePlaceholders?: ITranslatePlaceholders;
  header: IHeaderConfig;
}

export interface IContestsCapabilities {
  writeIns: boolean;
}

export type ITranslatePlaceholders = {
  [lang in 'de' | 'fr' | 'it' | 'rm' | 'en']: Record<string, string>
}

export interface IHeaderConfig {
  logoPath: IResponsiveConfig<string>;
  logoHeight: IResponsiveConfig<number>;
  reverse?: boolean;
  background?: string;
  bars?: IHeaderBarConfig[];
}

interface IHeaderBarConfig {
  height: IResponsiveConfig<number>;
  color: string;
}

interface IResponsiveConfig<T=unknown> {
  desktop: T;
  mobile: T;
}
